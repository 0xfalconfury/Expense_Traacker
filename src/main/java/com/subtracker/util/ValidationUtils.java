package com.subtracker.util;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.Subscription;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates subscription inputs and monetary strings.
 */
public final class ValidationUtils {

    public static final int MAX_CUSTOM_INTERVAL_DAYS = 3650;

    private ValidationUtils() {
    }

    public static BigDecimal parsePositiveAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Amount is required.");
        }
        String trimmed = raw.trim().replace(",", "");
        if (trimmed.equalsIgnoreCase("NaN") || trimmed.equalsIgnoreCase("Infinity") || trimmed.equalsIgnoreCase("-Infinity")) {
            throw new IllegalArgumentException("Amount must be a finite number.");
        }
        try {
            BigDecimal value = new BigDecimal(trimmed);
            if (value.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Amount must be greater than zero.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Amount must be a valid decimal number.");
        }
    }

    public static List<String> validate(Subscription sub) {
        List<String> errors = new ArrayList<>();
        if (sub == null) {
            errors.add("Subscription cannot be null.");
            return errors;
        }
        if (sub.getName() == null || sub.getName().trim().isEmpty()) {
            errors.add("Subscription name is required.");
        } else if (sub.getName().trim().length() > 120) {
            errors.add("Subscription name must be 120 characters or fewer.");
        }

        if (sub.getAmount() == null || sub.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Amount must be greater than zero.");
        }

        if (sub.getCurrencyCode() == null || !sub.getCurrencyCode().trim().matches("^[A-Za-z]{3}$")) {
            errors.add("Currency code must be a 3-letter ISO code (e.g., USD, EUR, BDT).");
        }

        if (sub.getBillingCycle() == null) {
            errors.add("Billing cycle is required.");
        } else if (sub.getBillingCycle() == BillingCycle.CUSTOM_DAYS) {
            Integer days = sub.getCustomIntervalDays();
            if (days == null || days < 1 || days > MAX_CUSTOM_INTERVAL_DAYS) {
                errors.add("Custom interval days must be between 1 and " + MAX_CUSTOM_INTERVAL_DAYS + ".");
            }
        }

        if (sub.getStartDate() == null) {
            errors.add("Start date is required.");
        } else {
            if (sub.getEndDate() != null && sub.getEndDate().isBefore(sub.getStartDate())) {
                errors.add("End date cannot be before start date.");
            }
            if (sub.getTrialEndDate() != null && sub.getTrialEndDate().isBefore(sub.getStartDate())) {
                errors.add("Trial end date cannot be before start date.");
            }
            if (sub.getTrialEndDate() != null && sub.getEndDate() != null && sub.getTrialEndDate().isAfter(sub.getEndDate())) {
                errors.add("Trial end date cannot be after end date.");
            }
        }

        if (sub.getAlertLeadDays() < 0 || sub.getAlertLeadDays() > 365) {
            errors.add("Alert lead days must be between 0 and 365.");
        }

        return errors;
    }

    public static void validateOrThrow(Subscription sub) {
        List<String> errors = validate(sub);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join(" ", errors));
        }
    }
}
