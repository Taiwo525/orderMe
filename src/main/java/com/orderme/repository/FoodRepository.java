package com.orderme.repository;

import com.orderme.model.Food;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoodRepository extends JpaRepository<Food, Long> {

    Page<Food> findByRestaurantId(Long restaurantId, Pageable pageable);

    List<Food> findByNameContainingIgnoreCase(String keyword);

    List<Food> findByRestaurantIdAndAvailable(Long restaurantId, boolean available);

    List<Food> findByCategoryId(Long categoryId);
}
