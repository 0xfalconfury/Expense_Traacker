package com.subtracker.model;

/**
 * Lifecycle status of a subscription.
 */
public enum SubscriptionStatus {
    ACTIVE("Active"),
    TRIAL("Trial"),
    PAUSED("Paused"),
    CANCELLED("Cancelled"),
    EXPIRED("Expired");

    private final String displayName;

    SubscriptionStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isBillable() {
        return this == ACTIVE || this == TRIAL;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static SubscriptionStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            return ACTIVE;
        }
        for (SubscriptionStatus status : values()) {
            if (status.name().equalsIgnoreCase(value.trim()) || status.displayName.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown subscription status: " + value);
    }
}
