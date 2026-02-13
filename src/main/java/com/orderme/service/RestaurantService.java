package com.orderme.service;

import com.orderme.dto.RestaurantDto;
import com.orderme.exception.ResourceNotFoundException;
import com.orderme.model.Restaurant;
import com.orderme.model.User;
import com.orderme.repository.RestaurantRepository;
import com.orderme.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final UserRepository userRepository;

    @Transactional
    @CacheEvict(value = "restaurants", allEntries = true)
    public Restaurant createRestaurant(RestaurantDto dto, Long userId) {
        log.info("Creating restaurant: {}", dto.getTitle());
        
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId.toString()));

        Restaurant restaurant = new Restaurant();
        restaurant.setTitle(dto.getTitle());
        restaurant.setDescription(dto.getDescription());
        restaurant.setImages(dto.getImages());
        restaurant.setUser(owner);
        restaurant.setContactInformation(dto.getContactInformation());
        restaurant.setRegisteredAt(LocalDateTime.now());
        restaurant.setOpen(false);

        return restaurantRepository.save(restaurant);
    }

    @Transactional
    @CacheEvict(value = "restaurants", allEntries = true)
    public Restaurant updateRestaurant(Long id, RestaurantDto dto) {
        log.info("Updating restaurant: {}", id);
        
        Restaurant restaurant = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", id.toString()));

        if (dto.getTitle() != null) restaurant.setTitle(dto.getTitle());
        if (dto.getDescription() != null) restaurant.setDescription(dto.getDescription());
        if (dto.getImages() != null) restaurant.setImages(dto.getImages());
        if (dto.getContactInformation() != null) restaurant.setContactInformation(dto.getContactInformation());

        return restaurantRepository.save(restaurant);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "restaurants", key = "#id")
    public Restaurant getRestaurantById(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", id.toString()));
    }

    @Transactional(readOnly = true)
    public Page<Restaurant> getAllRestaurants(Pageable pageable) {
        return restaurantRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<Restaurant> searchRestaurants(String keyword) {
        return restaurantRepository.findAll().stream()
                .filter(r -> r.getTitle().toLowerCase().contains(keyword.toLowerCase()))
                .toList();
    }

    @Transactional
    @CacheEvict(value = "restaurants", key = "#id")
    public void deleteRestaurant(Long id) {
        log.info("Deleting restaurant: {}", id);
        Restaurant restaurant = getRestaurantById(id);
        restaurantRepository.delete(restaurant);
    }

    @Transactional
    @CacheEvict(value = "restaurants", key = "#id")
    public Restaurant updateRestaurantStatus(Long id, boolean open) {
        Restaurant restaurant = getRestaurantById(id);
        restaurant.setOpen(open);
        return restaurantRepository.save(restaurant);
    }
}
