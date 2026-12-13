package com.subtracker.model;

/**
 * Supported billing frequencies for recurring subscriptions.
 */
public enum BillingCycle {
    WEEKLY("Weekly"),
    BIWEEKLY("Bi-Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    SEMI_ANNUAL("Semi-Annual"),
    ANNUAL("Annual"),
    CUSTOM_DAYS("Custom (Days)");

    private final String displayName;

    BillingCycle(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static BillingCycle fromString(String value) {
        if (value == null || value.isBlank()) {
            return MONTHLY;
        }
        String normalized = value.trim().toUpperCase().replace("-", "_").replace(" ", "_");
        for (BillingCycle cycle : values()) {
            if (cycle.name().equalsIgnoreCase(normalized) || cycle.displayName.equalsIgnoreCase(value.trim())) {
                return cycle;
            }
        }
        throw new IllegalArgumentException("Unknown billing cycle: " + value);
    }
}
