package com.orderme.service;

import com.orderme.dto.OrderRequest;
import com.orderme.exception.InvalidRequestException;
import com.orderme.exception.ResourceNotFoundException;
import com.orderme.model.*;
import com.orderme.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final CartService cartService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Transactional
    public Order createOrder(OrderRequest request, Long userId) {
        log.info("Creating order for user: {}", userId);

        User customer = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        Restaurant restaurant = restaurantRepository.findById(request.getRestaurantId())
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", request.getRestaurantId().toString()));

        if (!restaurant.isOpen()) {
            throw new InvalidRequestException("Restaurant is currently closed");
        }

        Cart cart = cartService.getCartByUserId(userId);
        if (cart.getItems().isEmpty()) {
            throw new InvalidRequestException("Cart is empty");
        }

        Order order = new Order();
        order.setCustomer(customer);
        order.setRestaurant(restaurant);
        order.setDeliveryAddress(request.getDeliveryAddress());
        order.setOrderStatus(OrderStatus.PENDING.name());
        order.setTotalPrice(cart.getTotal());
        order.setTotalItem(cart.getItems().size());
        order.setCreatedAt(LocalDate.now());

        Order savedOrder = orderRepository.save(order);
        cartService.clearCart(userId);

        // Audit log
        auditService.logOrder("ORDER_CREATED", savedOrder.getId(), userId,
                "Order created for restaurant: " + restaurant.getTitle());

        log.info("Order created successfully: {}", savedOrder.getId());
        return savedOrder;
    }

    @Transactional(readOnly = true)
    public Order getOrderById(Long orderId) {
        return orderRepository.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId.toString()));
    }

    @Transactional(readOnly = true)
    public Page<Order> getOrdersByCustomer(Long customerId, Pageable pageable) {
        return orderRepository.findByCustomerIdAndDeletedFalse(customerId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Order> getOrdersByRestaurant(Long restaurantId, Pageable pageable) {
        return orderRepository.findByRestaurantIdAndDeletedFalse(restaurantId, pageable);
    }

    @Transactional
    public Order updateOrderStatus(Long orderId, OrderStatus status) {
        log.info("Updating order {} to status: {}", orderId, status);
        
        Order order = getOrderById(orderId);
        String oldStatus = order.getOrderStatus();
        order.setOrderStatus(status.name());
        
        Order updated = orderRepository.save(order);

        // Send status update notification
        notificationService.sendOrderStatusUpdate(
                order.getCustomer().getEmail(),
                orderId,
                status.name(),
                order.getCustomer().getFullName());

        // Audit log
        auditService.logOrder("ORDER_STATUS_UPDATED", orderId, order.getCustomer().getId(),
                "Status changed from " + oldStatus + " to " + status.name());
        
        return updated;
    }

    @Transactional
    public void cancelOrder(Long orderId, Long userId) {
        log.info("Cancelling order: {}", orderId);
        
        Order order = getOrderById(orderId);
        
        if (!order.getCustomer().getId().equals(userId)) {
            throw new InvalidRequestException("You can only cancel your own orders");
        }

        if (!OrderStatus.PENDING.name().equals(order.getOrderStatus())) {
            throw new InvalidRequestException("Only pending orders can be cancelled");
        }

        order.setOrderStatus(OrderStatus.CANCELLED.name());
        orderRepository.save(order);
    }

    @Scheduled(cron = "0 */10 * * * *")
    @Transactional
    public void autoCancelExpiredOrders() {
        log.info("Auto-cancelling expired pending orders");
        
        LocalDateTime cutoffTime = LocalDateTime.now().minusMinutes(30);
        List<Order> expiredOrders = orderRepository.findPendingOrdersOlderThan(cutoffTime);

        for (Order order : expiredOrders) {
            order.setOrderStatus(OrderStatus.CANCELLED.name());
            orderRepository.save(order);
            log.info("Auto-cancelled order: {}", order.getId());
        }
    }
}
