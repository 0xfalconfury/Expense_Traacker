package com.subtracker.util;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilsTest {

    @Test
    void rejectsInvalidAmounts() {
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveAmount(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveAmount(""));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveAmount("0"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveAmount("-5.25"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveAmount("NaN"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveAmount("Infinity"));
        assertThrows(IllegalArgumentException.class, () -> ValidationUtils.parsePositiveAmount("abc"));
        assertEquals(new BigDecimal("19.99"), ValidationUtils.parsePositiveAmount("19.99"));
    }

    @Test
    void validatesDateRangesCustomDaysAndNames() {
        LocalDate start = LocalDate.of(2026, 6, 10);
        Subscription invalid = new Subscription(
                null, "   ", new BigDecimal("10.00"), "USD",
                BillingCycle.CUSTOM_DAYS, 0,
                start, start.minusDays(1), start.minusDays(2), start,
                Category.OTHER, PaymentMethod.CREDIT_CARD, SubscriptionStatus.ACTIVE, true, 7, "");

        List<String> errors = ValidationUtils.validate(invalid);
        assertTrue(errors.stream().anyMatch(e -> e.contains("name is required")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Custom interval days")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("End date cannot be before start date")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("Trial end date cannot be before start date")));
    }
}
