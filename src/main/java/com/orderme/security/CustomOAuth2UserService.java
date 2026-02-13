package com.orderme.security;

import com.orderme.model.AccountStatus;
import com.orderme.model.AuthProvider;
import com.orderme.model.User;
import com.orderme.model.UserRole;
import com.orderme.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Custom OAuth2 user service for Google authentication
 * Handles user creation and updates from OAuth2 providers
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserRepository userRepository;

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);

        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        log.info("Processing OAuth2 login from provider: {}", registrationId);

        return processOAuth2User(oAuth2User, registrationId);
    }

    private OAuth2User processOAuth2User(OAuth2User oAuth2User, String registrationId) {
        String email = oAuth2User.getAttribute("email");
        String name = oAuth2User.getAttribute("name");
        String picture = oAuth2User.getAttribute("picture");
        String providerId = oAuth2User.getAttribute("sub");

        if (email == null || email.isEmpty()) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        userRepository.findByEmailAndDeletedFalse(email)
                .map(existingUser -> updateExistingUser(existingUser, name, picture, providerId, registrationId))
                .orElseGet(() -> createNewUser(email, name, picture, providerId, registrationId));

        return oAuth2User;
    }

    private User updateExistingUser(User user, String name, String picture, String providerId, String registrationId) {
        log.info("Updating existing user from OAuth2: {}", user.getEmail());

        if (user.getProvider() == null || user.getProvider() == AuthProvider.LOCAL) {
            // Link OAuth2 account to existing local account
            user.setProvider(AuthProvider.valueOf(registrationId.toUpperCase()));
            user.setProviderId(providerId);
        }

        if (name != null && !name.isEmpty()) {
            user.setFullName(name);
        }

        if (picture != null && !picture.isEmpty()) {
            user.setProfileImageUrl(picture);
        }

        // Mark email as verified for OAuth2 users
        if (!user.getEmailVerified()) {
            user.verifyEmail();
        }

        user.recordSuccessfulLogin("OAuth2");

        return userRepository.save(user);
    }

    private User createNewUser(String email, String name, String picture, String providerId, String registrationId) {
        log.info("Creating new user from OAuth2: {}", email);

        User user = User.builder()
                .email(email.toLowerCase())
                .fullName(name != null ? name : "User")
                .profileImageUrl(picture)
                .provider(AuthProvider.valueOf(registrationId.toUpperCase()))
                .providerId(providerId)
                .userRole(UserRole.CUSTOMER)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .emailVerifiedAt(LocalDateTime.now())
                .build();

        return userRepository.save(user);
    }
}
