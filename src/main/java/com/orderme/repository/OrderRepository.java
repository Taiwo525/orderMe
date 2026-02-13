package com.orderme.repository;

import com.orderme.model.Order;
import com.orderme.model.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Order entity
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Find order by ID (not deleted)
     */
    Optional<Order> findByIdAndDeletedFalse(Long id);

    /**
     * Find all orders for a customer
     */
    Page<Order> findByCustomerIdAndDeletedFalse(Long customerId, Pageable pageable);

    /**
     * Find all orders for a restaurant
     */
    Page<Order> findByRestaurantIdAndDeletedFalse(Long restaurantId, Pageable pageable);

    /**
     * Find orders by status
     */
    List<Order> findByStatusAndDeletedFalse(OrderStatus status);

    /**
     * Find orders by customer and status
     */
    List<Order> findByCustomerIdAndStatusAndDeletedFalse(Long customerId, OrderStatus status);

    /**
     * Find pending orders older than specified time
     */
    @Query("SELECT o FROM Order o WHERE o.status = 'PENDING' AND o.createdAt < :cutoffTime AND o.deleted = false")
    List<Order> findPendingOrdersOlderThan(@Param("cutoffTime") LocalDateTime cutoffTime);

    /**
     * Count orders by customer
     */
    long countByCustomerIdAndDeletedFalse(Long customerId);

    /**
     * Check if it's users first order
     */
    @Query("SELECT COUNT(o) = 0 FROM Order o WHERE o.customer.id = :customerId AND o.deleted = false")
    boolean isFirstOrder(@Param("customerId") Long customerId);
}
