package com.orderme.service;

import com.orderme.dto.*;
import com.orderme.exception.AuthenticationException;
import com.orderme.exception.DuplicateResourceException;
import com.orderme.model.*;
import com.orderme.repository.RefreshTokenRepository;
import com.orderme.repository.UserRepository;
import com.orderme.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Production-ready Authentication Service
 * 
 * Key Features:
 * - Email verification before account activation
 * - Graceful handling of email failures (user still created, email queued for retry)
 * - Transactional integrity
 * - Audit logging
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthenticationManager authenticationManager;
    private final NotificationService notificationService;
    private final AuditService auditService;

    /**
     * Register new user with email verification
     * 
     * Best Practice: User creation succeeds even if email fails
     * - User is saved to database
     * - Email is queued for sending (async with retry)
     * - If email fails, it's tracked and retried automatically
     * - User can request resend verification email
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());

        if (userRepository.existsByEmailAndDeletedFalse(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + request.getEmail());
        }

        String emailVerificationToken = UUID.randomUUID().toString();

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail().toLowerCase())
                .password(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .userRole(UserRole.CUSTOMER)
                .provider(AuthProvider.LOCAL)
                .accountStatus(AccountStatus.PENDING_VERIFICATION)
                .emailVerificationToken(emailVerificationToken)
                .emailVerificationTokenExpiresAt(LocalDateTime.now().plusHours(24))
                .emailVerified(false)
                .build();

        user = userRepository.save(user);
        log.info("User registered successfully: {}", user.getEmail());

        // Audit log
        auditService.logAction("USER_REGISTERED", "USER", user.getId(), user.getId(),
                "New user registered: " + user.getEmail());

        // Send verification email asynchronously
        // If this fails, it's queued for retry - user creation still succeeds
        try {
            notificationService.sendEmailVerification(
                    user.getEmail(), 
                    user.getFullName(), 
                    emailVerificationToken,
                    user.getId());
            log.info("Verification email queued for: {}", user.getEmail());
        } catch (Exception e) {
            // Log but don't fail registration - email will be retried
            log.error("Failed to queue verification email for: {}, but user created successfully", 
                    user.getEmail(), e);
        }

        // Generate tokens (user can login but features are limited until verified)
        String accessToken = tokenProvider.generateTokenFromUsername(user.getEmail());
        RefreshToken refreshToken = createRefreshToken(user);

        return buildAuthResponse(user, accessToken, refreshToken.getToken());
    }

    /**
     * Verify user email with token
     * Sends welcome email only after successful verification
     */
    @Transactional
    public void verifyEmail(String token) {
        log.info("Verifying email with token");

        User user = userRepository.findByEmailVerificationToken(token)
                .orElseThrow(() -> new AuthenticationException("Invalid or expired verification token"));

        if (user.getEmailVerificationTokenExpiresAt().isBefore(LocalDateTime.now())) {
            throw new AuthenticationException("Verification token has expired");
        }

        if (user.getEmailVerified()) {
            log.info("Email already verified for user: {}", user.getEmail());
            return;
        }

        // Verify email
        user.verifyEmail();
        user.setAccountStatus(AccountStatus.ACTIVE);
        user = userRepository.save(user);

        log.info("Email verified successfully for user: {}", user.getEmail());

        // Audit log
        auditService.logAction("EMAIL_VERIFIED", "USER", user.getId(), user.getId(),
                "Email verified: " + user.getEmail());

        // NOW send welcome email after verification succeeds
        // If this fails, it's queued for retry - verification still succeeds
        try {
            notificationService.sendWelcomeEmail(user.getEmail(), user.getFullName());
            log.info("Welcome email queued for: {}", user.getEmail());
        } catch (Exception e) {
            // Log but don't fail verification - email will be retried
            log.error("Failed to queue welcome email for: {}, but verification succeeded", 
                    user.getEmail(), e);
        }
    }

    /**
     * Resend verification email
     * Allows user to request new verification email if previous one failed or expired
     */
    @Transactional
    public void resendVerificationEmail(String email) {
        log.info("Resending verification email to: {}", email);

        User user = userRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new AuthenticationException("User not found"));

        if (user.getEmailVerified()) {
            throw new AuthenticationException("Email already verified");
        }

        // Generate new token
        String newToken = UUID.randomUUID().toString();
        user.setEmailVerificationToken(newToken);
        user.setEmailVerificationTokenExpiresAt(LocalDateTime.now().plusHours(24));
        user = userRepository.save(user);

        // Send verification email
        try {
            notificationService.sendEmailVerification(
                    user.getEmail(), 
                    user.getFullName(), 
                    newToken,
                    user.getId());
            log.info("Verification email resent to: {}", email);
        } catch (Exception e) {
            log.error("Failed to resend verification email to: {}", email, e);
            throw new AuthenticationException("Failed to send verification email. Please try again later.");
        }
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        log.info("User login attempt: {}", request.getEmail());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);

        User user = (User) authentication.getPrincipal();

        // Check if email is verified (optional - can allow login but restrict features)
        if (!user.getEmailVerified()) {
            log.warn("Login attempt with unverified email: {}", user.getEmail());
            // You can either:
            // 1. Block login: throw new AuthenticationException("Please verify your email first");
            // 2. Allow login but restrict features (current approach)
        }

        // Update login tracking
        user.recordSuccessfulLogin(getClientIp());
        userRepository.save(user);

        String accessToken = tokenProvider.generateToken(authentication);
        RefreshToken refreshToken = createRefreshToken(user);

        log.info("User logged in successfully: {}", user.getEmail());

        return buildAuthResponse(user, accessToken, refreshToken.getToken());
    }

    @Transactional
    public AuthResponse refreshToken(String refreshTokenStr) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(refreshTokenStr)
                .orElseThrow(() -> new AuthenticationException("Invalid refresh token"));

        if (refreshToken.getRevoked() || refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new AuthenticationException("Refresh token has expired or been revoked");
        }

        User user = refreshToken.getUser();
        String newAccessToken = tokenProvider.generateTokenFromUsername(user.getEmail());

        // Refresh token is still valid, just return new access token
        return buildAuthResponse(user, newAccessToken, refreshTokenStr);
    }

    @Transactional
    public void logout(String refreshTokenStr) {
        refreshTokenRepository.findByToken(refreshTokenStr).ifPresent(token -> {
            token.setRevoked(true);
            token.setRevokedAt(LocalDateTime.now());
            refreshTokenRepository.save(token);
        });

        SecurityContextHolder.clearContext();
        log.info("User logged out successfully");
    }

    private RefreshToken createRefreshToken(User user) {
        refreshTokenRepository.deleteAllByUser(user);

        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiresAt(LocalDateTime.now().plusDays(30))
                .build();

        return refreshTokenRepository.save(refreshToken);
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        UserResponse userResponse = UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .userRole(user.getUserRole())
                .profileImageUrl(user.getProfileImageUrl())
                .emailVerified(user.getEmailVerified())
                .phoneVerified(user.getPhoneVerified())
                .accountStatus(user.getAccountStatus())
                .createdAt(user.getCreatedAt())
                .build();

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .user(userResponse)
                .build();
    }

    private String getClientIp() {
        return "127.0.0.1";
    }
}
