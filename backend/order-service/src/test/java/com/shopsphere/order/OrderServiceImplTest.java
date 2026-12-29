package com.shopsphere.order;

import com.shopsphere.order.client.ExternalServiceFacade;
import com.shopsphere.order.client.dto.ExternalPaymentRequest;
import com.shopsphere.order.client.dto.ExternalPaymentResponse;
import com.shopsphere.order.client.dto.ExternalProductDto;
import com.shopsphere.order.dto.ApiResponse;
import com.shopsphere.order.dto.CreateOrderRequest;
import com.shopsphere.order.dto.OrderItemRequest;
import com.shopsphere.order.dto.OrderResponse;
import com.shopsphere.order.entity.Order;
import com.shopsphere.order.entity.OrderItem;
import com.shopsphere.order.entity.OrderStatus;
import com.shopsphere.order.exception.BadRequestException;
import com.shopsphere.order.exception.InsufficientStockException;
import com.shopsphere.order.exception.ResourceNotFoundException;
import com.shopsphere.order.repository.OrderRepository;
import com.shopsphere.order.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ExternalServiceFacade externalServiceFacade;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    void placeOrderMultipleProductsSucceeds() {
        ExternalProductDto p1 = product(1L, "Headphones", new BigDecimal("5000.00"), 10, true);
        ExternalProductDto p2 = product(2L, "Keyboard", new BigDecimal("3000.00"), 8, true);

        when(externalServiceFacade.getProductById(1L)).thenReturn(ApiResponse.ok("ok", p1));
        when(externalServiceFacade.getProductById(2L)).thenReturn(ApiResponse.ok("ok", p2));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getId() == null) o.setId(50L);
            return o;
        });

        ExternalPaymentResponse payRes = new ExternalPaymentResponse();
        payRes.setId(77L);
        payRes.setPaymentStatus("SUCCESS");
        payRes.setTransactionReference("TXN-2026-XYZ");
        when(externalServiceFacade.processPayment(any(ExternalPaymentRequest.class)))
                .thenReturn(ApiResponse.ok("ok", payRes));

        CreateOrderRequest req = new CreateOrderRequest();
        req.setShippingAddress("221B MG Road, Bengaluru");
        req.setPaymentMethod("UPI_SIMULATED");
        req.setItems(List.of(new OrderItemRequest(1L, 2), new OrderItemRequest(2L, 1)));

        OrderResponse res = orderService.placeOrder(req, 5L);

        assertEquals(OrderStatus.PAID, res.getStatus());
        assertEquals(new BigDecimal("13000.00"), res.getTotalAmount());
        assertEquals(2, res.getOrderItems().size());
        assertFalse(res.getStockRestored());
        verify(externalServiceFacade).reduceStock(1L, 2);
        verify(externalServiceFacade).reduceStock(2L, 1);
    }

    @Test
    void placeOrderRestoresStockWhenPaymentFails() {
        ExternalProductDto p1 = product(1L, "Watch", new BigDecimal("4000.00"), 5, true);
        when(externalServiceFacade.getProductById(1L)).thenReturn(ApiResponse.ok("ok", p1));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getId() == null) o.setId(51L);
            return o;
        });

        ExternalPaymentResponse failed = new ExternalPaymentResponse();
        failed.setPaymentStatus("FAILED");
        when(externalServiceFacade.processPayment(any())).thenReturn(ApiResponse.ok("fail", failed));

        CreateOrderRequest req = new CreateOrderRequest();
        req.setShippingAddress("12 Park Street, Kolkata");
        req.setPaymentMethod("CARD_SIMULATED");
        req.setSimulatePaymentFailure(true);
        req.setItems(List.of(new OrderItemRequest(1L, 1)));

        OrderResponse res = orderService.placeOrder(req, 5L);

        assertEquals(OrderStatus.FAILED, res.getStatus());
        assertTrue(res.getStockRestored());
        verify(externalServiceFacade).restoreStock(1L, 1);
    }

    @Test
    void placeOrderRejectsInsufficientStock() {
        ExternalProductDto p1 = product(1L, "Monitor", new BigDecimal("25000.00"), 2, true);
        when(externalServiceFacade.getProductById(1L)).thenReturn(ApiResponse.ok("ok", p1));

        CreateOrderRequest req = new CreateOrderRequest();
        req.setShippingAddress("100 Anna Salai, Chennai");
        req.setPaymentMethod("UPI_SIMULATED");
        req.setItems(List.of(new OrderItemRequest(1L, 5)));

        assertThrows(InsufficientStockException.class, () -> orderService.placeOrder(req, 5L));
        verify(externalServiceFacade, never()).reduceStock(anyLong(), anyInt());
    }

    @Test
    void placeOrderRejectsInvalidProduct() {
        when(externalServiceFacade.getProductById(999L)).thenReturn(ApiResponse.ok("missing", null));

        CreateOrderRequest req = new CreateOrderRequest();
        req.setShippingAddress("123 Main Road, Pune");
        req.setPaymentMethod("COD");
        req.setItems(List.of(new OrderItemRequest(999L, 1)));

        assertThrows(ResourceNotFoundException.class, () -> orderService.placeOrder(req, 5L));
    }

    @Test
    void placeOrderRejectsInvalidQuantity() {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setShippingAddress("123 Main Road, Pune");
        req.setPaymentMethod("COD");
        req.setItems(List.of(new OrderItemRequest(1L, 0)));

        assertThrows(BadRequestException.class, () -> orderService.placeOrder(req, 5L));
    }

    @Test
    void cancelOrderRestoresStockOnlyOnce() {
        Order order = new Order();
        order.setId(80L);
        order.setUserId(5L);
        order.setOrderNumber("ORD-TEST-80");
        order.setStatus(OrderStatus.CONFIRMED);
        order.setStockRestored(false);

        OrderItem item = new OrderItem();
        item.setProductId(1L);
        item.setProductNameSnapshot("Lamp");
        item.setQuantity(3);
        item.setUnitPrice(new BigDecimal("1000.00"));
        item.setSubtotal(new BigDecimal("3000.00"));
        order.addItem(item);

        when(orderRepository.findById(80L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse cancelled = orderService.cancelOrder(80L, 5L, false);

        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
        assertTrue(cancelled.getStockRestored());
        verify(externalServiceFacade, times(1)).restoreStock(1L, 3);

        // Second cancel call must be rejected and never restore stock twice
        assertThrows(BadRequestException.class, () -> orderService.cancelOrder(80L, 5L, false));
        verify(externalServiceFacade, times(1)).restoreStock(1L, 3);
    }

    private ExternalProductDto product(Long id, String name, BigDecimal price, int qty, boolean active) {
        ExternalProductDto dto = new ExternalProductDto();
        dto.setId(id);
        dto.setName(name);
        dto.setPrice(price);
        dto.setQuantity(qty);
        dto.setActive(active);
        return dto;
    }
}
