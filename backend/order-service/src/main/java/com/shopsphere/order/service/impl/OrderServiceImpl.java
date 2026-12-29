package com.shopsphere.order.service.impl;

import com.shopsphere.order.client.ExternalServiceFacade;
import com.shopsphere.order.client.dto.ExternalPaymentRequest;
import com.shopsphere.order.client.dto.ExternalPaymentResponse;
import com.shopsphere.order.client.dto.ExternalProductDto;
import com.shopsphere.order.dto.*;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.entity.OrderStatus;
import com.shopsphere.order.exception.BadRequestException;
import com.shopsphere.order.exception.InsufficientStockException;
import com.shopsphere.order.exception.ResourceNotFoundException;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.order.service.OrderService;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);
    private static final Set<String> VALID_PAYMENT_METHODS = Set.of("COD", "UPI_SIMULATED", "CARD_SIMULATED");

    private final OrderRepository orderRepository;
    private final ExternalServiceFacade externalServiceFacade;

    public OrderServiceImpl(OrderRepository orderRepository, ExternalServiceFacade externalServiceFacade) {
        this.orderRepository = orderRepository;
        this.externalServiceFacade = externalServiceFacade;
    }

    @Override
    @Transactional
    public OrderResponse placeOrder(CreateOrderRequest request, Long authenticatedUserId) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BadRequestException("Order must contain at least one product item.");
        }

        // Idempotency guard: if client retries with the same key, return the original order
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            Optional<Order> existing = orderRepository.findByIdempotencyKey(request.getIdempotencyKey().trim());
            if (existing.isPresent()) {
                log.info("Returning existing order for idempotencyKey={}", request.getIdempotencyKey());
                return mapToResponse(existing.get());
            }
        }

        String paymentMethod = request.getPaymentMethod().trim().toUpperCase();
        if (!VALID_PAYMENT_METHODS.contains(paymentMethod)) {
            throw new BadRequestException("Unsupported payment method. Use COD, UPI_SIMULATED, or CARD_SIMULATED.");
        }

        Long targetUserId = authenticatedUserId != null ? authenticatedUserId : request.getUserId();
        if (targetUserId == null || targetUserId <= 0) {
            throw new BadRequestException("Valid userId is required.");
        }

        // Merge duplicate productIds in the same cart request
        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (OrderItemRequest item : request.getItems()) {
            if (item.getProductId() == null || item.getProductId() <= 0) {
                throw new BadRequestException("Invalid product ID.");
            }
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BadRequestException("Item quantity must be at least 1.");
            }
            mergedQuantities.merge(item.getProductId(), item.getQuantity(), Integer::sum);
        }

        // Step 1: Validate every product & stock availability against Product Service (authoritative prices!)
        Map<Long, ExternalProductDto> validatedProducts = new LinkedHashMap<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            Long productId = entry.getKey();
            int qty = entry.getValue();

            ExternalProductDto product = fetchProductOrThrow(productId);
            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BadRequestException("Product '" + product.getName() + "' is currently unavailable.");
            }
            if (product.getQuantity() == null || product.getQuantity() < qty) {
                throw new InsufficientStockException(
                        "Insufficient stock for '" + product.getName() + "'. Available: "
                                + product.getQuantity() + ", requested: " + qty);
            }

            validatedProducts.put(productId, product);
            totalAmount = totalAmount.add(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        }

        // Step 2: Reduce stock across Product Service and record successful reductions for rollback compensation
        Map<Long, Integer> reducedItems = new LinkedHashMap<>();
        try {
            for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
                externalServiceFacade.reduceStock(entry.getKey(), entry.getValue());
                reducedItems.put(entry.getKey(), entry.getValue());
            }
        } catch (FeignException ex) {
            log.warn("Stock reduction failed during order placement. Compensating {} item(s).", reducedItems.size());
            compensateStockRestore(reducedItems);
            if (ex.status() == 409) {
                throw new InsufficientStockException("Insufficient stock while confirming your order. Please refresh your cart.");
            }
            throw new BadRequestException("Unable to reserve product inventory: " + ex.getMessage());
        } catch (RuntimeException ex) {
            compensateStockRestore(reducedItems);
            throw ex;
        }

        // Step 3: Persist order locally inside orderdb (local DB transaction)
        Order order = new Order();
        order.setUserId(targetUserId);
        order.setOrderNumber(generateOrderNumber());
        order.setTotalAmount(totalAmount);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setShippingAddress(request.getShippingAddress().trim());
        order.setPaymentMethod(paymentMethod);
        order.setPaymentStatus("INITIATED");
        order.setStockRestored(false);
        if (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank()) {
            order.setIdempotencyKey(request.getIdempotencyKey().trim());
        }

        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            ExternalProductDto product = validatedProducts.get(entry.getKey());
            int qty = entry.getValue();

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setProductNameSnapshot(product.getName());
            orderItem.setQuantity(qty);
            orderItem.setUnitPrice(product.getPrice());
            orderItem.setSubtotal(product.getPrice().multiply(BigDecimal.valueOf(qty)));
            order.addItem(orderItem);
        }

        Order savedOrder;
        try {
            savedOrder = orderRepository.save(order);
        } catch (RuntimeException ex) {
            compensateStockRestore(reducedItems);
            throw ex;
        }

        // Step 4: Call Payment Service (outside Product DB transaction — compensate on failure!)
        ExternalPaymentRequest paymentRequest = new ExternalPaymentRequest(
                savedOrder.getId(),
                savedOrder.getUserId(),
                savedOrder.getTotalAmount(),
                paymentMethod,
                Boolean.TRUE.equals(request.getSimulatePaymentFailure())
        );

        try {
            ApiResponse<ExternalPaymentResponse> paymentApiRes = externalServiceFacade.processPayment(paymentRequest);
            ExternalPaymentResponse paymentData = paymentApiRes != null ? paymentApiRes.getData() : null;

            if (paymentData != null && "SUCCESS".equalsIgnoreCase(paymentData.getPaymentStatus())) {
                savedOrder.setStatus(OrderStatus.PAID);
                savedOrder.setPaymentStatus("SUCCESS");
                savedOrder.setTransactionReference(paymentData.getTransactionReference());
                log.info("Order {} paid successfully (ref={})", savedOrder.getOrderNumber(), paymentData.getTransactionReference());
            } else {
                // Compensate by restoring stock exactly once when simulated payment fails
                savedOrder.setStatus(OrderStatus.FAILED);
                savedOrder.setPaymentStatus("FAILED");
                if (paymentData != null) {
                    savedOrder.setTransactionReference(paymentData.getTransactionReference());
                }
                if (!Boolean.TRUE.equals(savedOrder.getStockRestored())) {
                    compensateStockRestore(reducedItems);
                    savedOrder.setStockRestored(true);
                }
                log.warn("Order {} payment FAILED. Stock compensated.", savedOrder.getOrderNumber());
            }
        } catch (Exception ex) {
            log.error("Payment Service error for order {}. Compensating stock.", savedOrder.getOrderNumber(), ex);
            savedOrder.setStatus(OrderStatus.FAILED);
            savedOrder.setPaymentStatus("FAILED");
            if (!Boolean.TRUE.equals(savedOrder.getStockRestored())) {
                compensateStockRestore(reducedItems);
                savedOrder.setStockRestored(true);
            }
        }

        return mapToResponse(orderRepository.save(savedOrder));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAllByOrderByOrderDateDesc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id, Long requesterUserId, boolean isAdmin) {
        Order order = findByIdOrThrow(id);
        enforceOwnership(order, requesterUserId, isAdmin);
        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByUserId(Long userId, Long requesterUserId, boolean isAdmin) {
        if (!isAdmin && (requesterUserId == null || !requesterUserId.equals(userId))) {
            throw new AccessDeniedException("You can only view your own orders.");
        }
        return orderRepository.findByUserIdOrderByOrderDateDesc(userId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long id, OrderStatus status) {
        Order order = findByIdOrThrow(id);
        order.setStatus(status);
        log.info("Admin updated order {} status to {}", order.getOrderNumber(), status);
        return mapToResponse(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long id, Long requesterUserId, boolean isAdmin) {
        Order order = findByIdOrThrow(id);
        enforceOwnership(order, requesterUserId, isAdmin);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException("Order is already cancelled.");
        }
        if (order.getStatus() == OrderStatus.SHIPPED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new BadRequestException("Orders that are already shipped or delivered cannot be cancelled.");
        }

        OrderStatus previousStatus = order.getStatus();

        // Guard against duplicate stock restoration
        if (!Boolean.TRUE.equals(order.getStockRestored())) {
            Map<Long, Integer> toRestore = new LinkedHashMap<>();
            for (OrderItem item : order.getOrderItems()) {
                toRestore.merge(item.getProductId(), item.getQuantity(), Integer::sum);
            }
            compensateStockRestore(toRestore);
            order.setStockRestored(true);
            log.info("Restored stock for cancelled order {}", order.getOrderNumber());
        }

        // Best-effort simulated refund if payment had succeeded
        if (previousStatus == OrderStatus.PAID) {
            try {
                ApiResponse<ExternalPaymentResponse> paymentRes = externalServiceFacade.getPaymentByOrderId(order.getId());
                if (paymentRes != null && paymentRes.getData() != null && "SUCCESS".equals(paymentRes.getData().getPaymentStatus())) {
                    externalServiceFacade.refundPayment(paymentRes.getData().getId());
                    order.setPaymentStatus("REFUNDED");
                }
            } catch (Exception ex) {
                log.warn("Could not auto-refund payment for cancelled order {}: {}", order.getOrderNumber(), ex.getMessage());
            }
        }

        order.setStatus(OrderStatus.CANCELLED);
        return mapToResponse(orderRepository.save(order));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getOrderSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalOrders", orderRepository.count());
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            byStatus.put(status.name(), orderRepository.countByStatus(status));
        }
        summary.put("byStatus", byStatus);
        return summary;
    }

    private ExternalProductDto fetchProductOrThrow(Long productId) {
        try {
            ApiResponse<ExternalProductDto> res = externalServiceFacade.getProductById(productId);
            if (res == null || res.getData() == null) {
                throw new ResourceNotFoundException("Product not found with id: " + productId);
            }
            return res.getData();
        } catch (FeignException.NotFound ex) {
            throw new ResourceNotFoundException("Product not found with id: " + productId);
        } catch (FeignException ex) {
            throw new BadRequestException("Unable to reach Product Service for product id=" + productId);
        }
    }

    private void compensateStockRestore(Map<Long, Integer> reducedItems) {
        for (Map.Entry<Long, Integer> entry : reducedItems.entrySet()) {
            try {
                externalServiceFacade.restoreStock(entry.getKey(), entry.getValue());
            } catch (Exception ex) {
                log.error("CRITICAL: Failed to restore stock compensation for productId={} qty={}: {}",
                        entry.getKey(), entry.getValue(), ex.getMessage());
            }
        }
    }

    private void enforceOwnership(Order order, Long requesterUserId, boolean isAdmin) {
        if (!isAdmin && (requesterUserId == null || !requesterUserId.equals(order.getUserId()))) {
            throw new AccessDeniedException("You do not have permission to access this order.");
        }
    }

    private Order findByIdOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + id));
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "ORD-" + datePart + "-" + randomPart;
    }

    private OrderResponse mapToResponse(Order order) {
        OrderResponse res = new OrderResponse();
        res.setId(order.getId());
        res.setUserId(order.getUserId());
        res.setOrderNumber(order.getOrderNumber());
        res.setOrderDate(order.getOrderDate());
        res.setTotalAmount(order.getTotalAmount());
        res.setStatus(order.getStatus());
        res.setShippingAddress(order.getShippingAddress());
        res.setPaymentMethod(order.getPaymentMethod());
        res.setPaymentStatus(order.getPaymentStatus());
        res.setTransactionReference(order.getTransactionReference());
        res.setStockRestored(order.getStockRestored());
        res.setUpdatedAt(order.getUpdatedAt());

        List<OrderItemResponse> items = order.getOrderItems().stream().map(item -> {
            OrderItemResponse ir = new OrderItemResponse();
            ir.setId(item.getId());
            ir.setProductId(item.getProductId());
            ir.setProductNameSnapshot(item.getProductNameSnapshot());
            ir.setQuantity(item.getQuantity());
            ir.setUnitPrice(item.getUnitPrice());
            ir.setSubtotal(item.getSubtotal());
            return ir;
        }).toList();
        res.setOrderItems(items);
        return res;
    }
}
