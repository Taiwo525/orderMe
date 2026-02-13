package com.orderme.repository;

import com.orderme.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for User entity
 * Provides database operations for user management
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Find a user by email (case-insensitive)
     */
    @Query("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email) AND u.deleted = false")
    Optional<User> findByEmailIgnoreCaseAndDeletedFalse(@Param("email") String email);

    /**
     * Find a user by email (active only)
     */
    Optional<User> findByEmailAndDeletedFalse(String email);

    /**
     * Check if email exists
     */
    boolean existsByEmailAndDeletedFalse(String email);

    /**
     * Find user by OAuth2 provider and provider ID
     */
    Optional<User> findByProviderAndProviderIdAndDeletedFalse(com.orderme.model.AuthProvider provider,
            String providerId);

    /**
     * Find user by emailVerificationToken
     */
    Optional<User> findByEmailVerificationToken(String token);

    /**
     * Find user by resetPasswordToken
     */
    Optional<User> findByResetPasswordToken(String token);
}
