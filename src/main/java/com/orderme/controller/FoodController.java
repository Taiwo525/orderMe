package com.orderme.controller;

import com.orderme.dto.FoodRequest;
import com.orderme.model.Food;
import com.orderme.service.FoodService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/foods")
@RequiredArgsConstructor
public class FoodController {

    private final FoodService foodService;

    @PostMapping("/restaurant/{restaurantId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESTAURANT_OWNER')")
    public ResponseEntity<Food> createFood(
            @PathVariable Long restaurantId,
            @Valid @RequestBody FoodRequest request) {
        Food food = foodService.createFood(request, restaurantId);
        return ResponseEntity.status(HttpStatus.CREATED).body(food);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Food> getFood(@PathVariable Long id) {
        Food food = foodService.getFoodById(id);
        return ResponseEntity.ok(food);
    }

    @GetMapping("/restaurant/{restaurantId}")
    public ResponseEntity<Page<Food>> getFoodsByRestaurant(
            @PathVariable Long restaurantId,
            Pageable pageable) {
        Page<Food> foods = foodService.getFoodsByRestaurant(restaurantId, pageable);
        return ResponseEntity.ok(foods);
    }

    @GetMapping("/search")
    public ResponseEntity<List<Food>> searchFood(@RequestParam String keyword) {
        List<Food> foods = foodService.searchFood(keyword);
        return ResponseEntity.ok(foods);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESTAURANT_OWNER')")
    public ResponseEntity<Food> updateFood(
            @PathVariable Long id,
            @Valid @RequestBody FoodRequest request) {
        Food food = foodService.updateFood(id, request);
        return ResponseEntity.ok(food);
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESTAURANT_OWNER')")
    public ResponseEntity<Food> updateFoodAvailability(
            @PathVariable Long id,
            @RequestParam boolean available) {
        Food food = foodService.updateFoodAvailability(id, available);
        return ResponseEntity.ok(food);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESTAURANT_OWNER')")
    public ResponseEntity<Void> deleteFood(@PathVariable Long id) {
        foodService.deleteFood(id);
        return ResponseEntity.noContent().build();
    }
}
