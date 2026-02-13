package com.orderme.model;

/**
 * OAuth2 authentication provider enum
 */
public enum AuthProvider {
    /**
     * Local authentication (email/password)
     */
    LOCAL,

    /**
     * Google OAuth2
     */
    GOOGLE,

    /**
     * Facebook OAuth2
     */
    FACEBOOK,

    /**
     * Apple Sign In
     */
    APPLE,

    /**
     * Twitter OAuth2
     */
    TWITTER,

    /**
     * GitHub OAuth2
     */
    GITHUB
}
