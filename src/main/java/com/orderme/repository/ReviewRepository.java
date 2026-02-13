package com.orderme.repository;

import com.orderme.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for Review entity
 */
@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    /**
     * Find reviews for a restaurant
     */
    Page<Review> findByRestaurantIdAndApprovedTrueAndDeletedFalse(Long restaurantId, Pageable pageable);

    /**
     * Find reviews by user
     */
    Page<Review> findByUserIdAndDeletedFalse(Long userId, Pageable pageable);

    /**
     * Find reviews pending moderation
     */
    List<Review> findByApprovedFalseAndDeletedFalse();

    /**
     * Find flagged reviews
     */
    List<Review> findByFlaggedTrueAndDeletedFalse();

    /**
     * Calculate average restaurant rating
     */
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.restaurant.id = :restaurantId AND r.approved = true AND r.deleted = false")
    Double calculateAverageRating(@Param("restaurantId") Long restaurantId);

    /**
     * Count reviews for a restaurant
     */
    long countByRestaurantIdAndApprovedTrueAndDeletedFalse(Long restaurantId);
}
