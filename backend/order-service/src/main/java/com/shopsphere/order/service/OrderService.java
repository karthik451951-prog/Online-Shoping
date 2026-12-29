package com.shopsphere.order.service;

import com.shopsphere.order.dto.CreateOrderRequest;
import com.shopsphere.order.dto.OrderResponse;
import com.shopsphere.order.entity.OrderStatus;

import java.util.List;
import java.util.Map;

public interface OrderService {

    OrderResponse placeOrder(CreateOrderRequest request, Long authenticatedUserId);

    List<OrderResponse> getAllOrders();

    OrderResponse getOrderById(Long id, Long requesterUserId, boolean isAdmin);

    List<OrderResponse> getOrdersByUserId(Long userId, Long requesterUserId, boolean isAdmin);

    OrderResponse updateOrderStatus(Long id, OrderStatus status);

    OrderResponse cancelOrder(Long id, Long requesterUserId, boolean isAdmin);

    Map<String, Object> getOrderSummary();
}
