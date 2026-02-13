package com.orderme.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FoodRequest {

    @NotBlank(message = "Food name is required")
    private String name;

    private String description;

    @Positive(message = "Price must be positive")
    private double price;

    @NotNull(message = "Category is required")
    private Long categoryId;

    private List<String> images;

    private boolean vegetarian;

    private boolean seasonal;
}
