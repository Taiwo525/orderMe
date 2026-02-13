package com.orderme.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;

    @ManyToOne
    private User customer;
    
    @JsonIgnore
    @ManyToOne
    private Restaurant restaurant;
    
    private Long totalAmount;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @OneToMany
    private List<OrderItem> items;
    
    @JsonIgnore
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<Payment> payments;
    
    private int totalItem;
    private int totalPrice;

    @ManyToOne
    private Address deliveryAddress;
    
    private LocalDate createdAt;
    
    @Column(nullable = false)
    private Boolean deleted = false;
    
    // Backward compatibility
    public String getOrderStatus() {
        return status != null ? status.name() : null;
    }
    
    public void setOrderStatus(String status) {
        this.status = OrderStatus.valueOf(status);
    }
}
