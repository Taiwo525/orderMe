package com.orderme.service;

import com.orderme.dto.FoodRequest;
import com.orderme.exception.ResourceNotFoundException;
import com.orderme.model.Category;
import com.orderme.model.Food;
import com.orderme.model.Restaurant;
import com.orderme.repository.CategoryRepository;
import com.orderme.repository.FoodRepository;
import com.orderme.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FoodService {

    private final FoodRepository foodRepository;
    private final RestaurantRepository restaurantRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    public Food createFood(FoodRequest request, Long restaurantId) {
        log.info("Creating food item: {}", request.getName());

        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId.toString()));

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId().toString()));

        Food food = new Food();
        food.setName(request.getName());
        food.setDescription(request.getDescription());
        food.setPrice(request.getPrice());
        food.setCategory(category);
        food.setImage(request.getImages());
        food.setRestaurant(restaurant);
        food.setAvailable(true);
        food.setVegetarian(request.isVegetarian());
        food.setSeasonal(request.isSeasonal());
        food.setCreatedAt(LocalDate.now());

        return foodRepository.save(food);
    }

    @Transactional
    public Food updateFood(Long foodId, FoodRequest request) {
        log.info("Updating food item: {}", foodId);

        Food food = foodRepository.findById(foodId)
                .orElseThrow(() -> new ResourceNotFoundException("Food", foodId.toString()));

        if (request.getName() != null) food.setName(request.getName());
        if (request.getDescription() != null) food.setDescription(request.getDescription());
        if (request.getPrice() > 0) food.setPrice(request.getPrice());
        if (request.getImages() != null) food.setImage(request.getImages());
        food.setVegetarian(request.isVegetarian());
        food.setSeasonal(request.isSeasonal());
        food.setUpdatedAt(LocalDate.now());

        return foodRepository.save(food);
    }

    @Transactional(readOnly = true)
    public Food getFoodById(Long foodId) {
        return foodRepository.findById(foodId)
                .orElseThrow(() -> new ResourceNotFoundException("Food", foodId.toString()));
    }

    @Transactional(readOnly = true)
    public Page<Food> getFoodsByRestaurant(Long restaurantId, Pageable pageable) {
        return foodRepository.findByRestaurantId(restaurantId, pageable);
    }

    @Transactional(readOnly = true)
    public List<Food> searchFood(String keyword) {
        return foodRepository.findByNameContainingIgnoreCase(keyword);
    }

    @Transactional
    public Food updateFoodAvailability(Long foodId, boolean available) {
        Food food = getFoodById(foodId);
        food.setAvailable(available);
        return foodRepository.save(food);
    }

    @Transactional
    public void deleteFood(Long foodId) {
        Food food = getFoodById(foodId);
        foodRepository.delete(food);
    }
}
