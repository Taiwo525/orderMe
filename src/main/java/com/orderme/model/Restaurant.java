package com.orderme.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
public class Restaurant {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    private String title;
    private String description;
    @ElementCollection
    @Column(length = 1000)
    private List<String> images;
    @OneToOne
    private User user;
    @ManyToOne
    private Address address;
    @Embedded
    private ContactInformation contactInformation;
    @OneToMany(mappedBy = "restaurant", cascade = CascadeType.ALL)
    private List<Order>  orders = new ArrayList<>();
    private LocalDateTime registeredAt;
    private boolean open;
    @JsonIgnore
    @OneToMany(mappedBy = "restaurant", cascade = CascadeType.ALL)
    private List<Food> foods = new ArrayList<>();

}
