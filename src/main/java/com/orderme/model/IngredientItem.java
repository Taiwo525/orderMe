package com.orderme.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class IngredientItem {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
    private String name;
    @ManyToOne
    private IngredientCategory ingredientCategory;
    @ManyToOne
    @JsonIgnore
    private Restaurant restaurant;
    private boolean inStock = true;

}
