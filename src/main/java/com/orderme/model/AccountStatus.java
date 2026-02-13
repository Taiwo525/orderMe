package com.orderme.model;

/**
 * Account status enum
 */
public enum AccountStatus {
    /**
     * Account is active and can be used
     */
    ACTIVE,

    /**
     * Account is pending email verification
     */
    PENDING_VERIFICATION,

    /**
     * Account is suspended temporarily
     */
    SUSPENDED,

    /**
     * Account is locked (too many failed login attempts)
     */
    LOCKED,

    /**
     * Account is banned permanently
     */
    BANNED,

    /**
     * Account is inactive (hasn't been used for a long time)
     */
    INACTIVE
}
