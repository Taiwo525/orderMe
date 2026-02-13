package com.orderme.repository;

import com.orderme.model.Restaurant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Restaurant entity
 */
@Repository
public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    /**
     * Find restaurant by ID (not deleted)
     */
    Optional<Restaurant> findByIdAndDeletedFalse(Long id);

    /**
     * Find all active restaurants
     */
    Page<Restaurant> findAllByOpenAndDeletedFalse(Boolean open, Pageable pageable);

    /**
     * Find restaurants by cuisine type
     */
    @Query("SELECT r FROM Restaurant r WHERE :cuisineType MEMBER OF r.cuisineType AND r.deleted = false")
    List<Restaurant> findByCuisineType(@Param("cuisineType") String cuisineType);

    /**
     * Search restaurants by name (case-insensitive)
     */
    @Query("SELECT r FROM Restaurant r WHERE LOWER(r.name) LIKE LOWER(CONCAT('%', :searchTerm, '%')) AND r.deleted = false")
    Page<Restaurant> searchByName(@Param("searchTerm") String searchTerm, Pageable pageable);

    /**
     * Find restaurants by owner
     */
    List<Restaurant> findByOwnerIdAndDeletedFalse(Long ownerId);
}
