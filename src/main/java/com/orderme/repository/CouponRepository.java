package com.orderme.repository;

import com.orderme.model.Coupon;
import com.orderme.model.CouponApplicability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Coupon entity
 */
@Repository
public interface CouponRepository extends JpaRepository<Coupon, Long> {

    /**
     * Find coupon by code (case-insensitive)
     */
    @Query("SELECT c FROM Coupon c WHERE LOWER(c.code) = LOWER(:code) AND c.deleted = false")
    Optional<Coupon> findByCodeIgnoreCaseAndDeletedFalse(@Param("code") String code);

    /**
     * Find all active valid coupons
     */
    @Query("SELECT c FROM Coupon c WHERE c.active = true AND c.deleted = false AND c.validFrom <= :now AND c.validUntil >= :now")
    List<Coupon> findActiveCoupons(@Param("now") LocalDateTime now);

    /**
     * Find valid coupons for a specific restaurant
     */
    @Query("SELECT c FROM Coupon c WHERE c.applicability = :applicability AND c.restaurant.id = :restaurantId AND c.active = true AND c.deleted = false AND c.validFrom <= :now AND c.validUntil >= :now")
    List<Coupon> findValidRestaurantCoupons(@Param("applicability") CouponApplicability applicability,
            @Param("restaurantId") Long restaurantId, @Param("now") LocalDateTime now);
}
