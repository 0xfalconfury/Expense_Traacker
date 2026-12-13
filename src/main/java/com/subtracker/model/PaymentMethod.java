package com.subtracker.model;

/**
 * Payment methods used for recurring charges.
 */
public enum PaymentMethod {
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    BANK_TRANSFER("Bank Transfer"),
    PAYPAL("PayPal"),
    APPLE_PAY("Apple Pay"),
    GOOGLE_PAY("Google Pay"),
    CRYPTO("Crypto"),
    OTHER("Other");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static PaymentMethod fromString(String value) {
        if (value == null || value.isBlank()) {
            return OTHER;
        }
        String trimmed = value.trim();
        for (PaymentMethod method : values()) {
            if (method.name().equalsIgnoreCase(trimmed) || method.displayName.equalsIgnoreCase(trimmed)) {
                return method;
            }
        }
        return OTHER;
    }
}
