package com.subtracker.service;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.BurnRateSummary;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BillingCalculatorServiceTest {

    private final BillingCalculatorService calculator = new BillingCalculatorService();
    private final LocalDate today = LocalDate.of(2026, 6, 15);

    private Subscription createSub(String name, String amount, String currency,
                                   BillingCycle cycle, Integer customDays,
                                   SubscriptionStatus status, LocalDate endDate) {
        return new Subscription(
                1L, name, new BigDecimal(amount), currency, cycle, customDays,
                today.minusMonths(1), endDate, null, today.plusDays(10),
                Category.CLOUD_DEV, PaymentMethod.CREDIT_CARD, status, true, 7, "");
    }

    @Test
    void normalizesAllBillingCyclesWithBigDecimalSafety() {
        // WEEKLY: 10.00 * 52 / 12 = 43.3333... -> 43.33
        assertEquals(new BigDecimal("43.33"),
                calculator.normalizeToMonthly(createSub("W", "10.00", "USD", BillingCycle.WEEKLY, null, SubscriptionStatus.ACTIVE, null)));
        assertEquals(new BigDecimal("520.00"),
                calculator.normalizeToYearly(createSub("W", "10.00", "USD", BillingCycle.WEEKLY, null, SubscriptionStatus.ACTIVE, null)));

        // BIWEEKLY: 15.00 * 26 / 12 = 32.50
        assertEquals(new BigDecimal("32.50"),
                calculator.normalizeToMonthly(createSub("BW", "15.00", "USD", BillingCycle.BIWEEKLY, null, SubscriptionStatus.ACTIVE, null)));
        assertEquals(new BigDecimal("390.00"),
                calculator.normalizeToYearly(createSub("BW", "15.00", "USD", BillingCycle.BIWEEKLY, null, SubscriptionStatus.ACTIVE, null)));

        // MONTHLY: 19.99
        assertEquals(new BigDecimal("19.99"),
                calculator.normalizeToMonthly(createSub("M", "19.99", "USD", BillingCycle.MONTHLY, null, SubscriptionStatus.ACTIVE, null)));
        assertEquals(new BigDecimal("239.88"),
                calculator.normalizeToYearly(createSub("M", "19.99", "USD", BillingCycle.MONTHLY, null, SubscriptionStatus.ACTIVE, null)));

        // QUARTERLY: 10.00 / 3 = 3.33 (non-terminating division must not throw)
        assertEquals(new BigDecimal("3.33"),
                calculator.normalizeToMonthly(createSub("Q", "10.00", "USD", BillingCycle.QUARTERLY, null, SubscriptionStatus.ACTIVE, null)));
        assertEquals(new BigDecimal("40.00"),
                calculator.normalizeToYearly(createSub("Q", "10.00", "USD", BillingCycle.QUARTERLY, null, SubscriptionStatus.ACTIVE, null)));

        // SEMI_ANNUAL: 60.00 / 6 = 10.00
        assertEquals(new BigDecimal("10.00"),
                calculator.normalizeToMonthly(createSub("SA", "60.00", "USD", BillingCycle.SEMI_ANNUAL, null, SubscriptionStatus.ACTIVE, null)));
        assertEquals(new BigDecimal("120.00"),
                calculator.normalizeToYearly(createSub("SA", "60.00", "USD", BillingCycle.SEMI_ANNUAL, null, SubscriptionStatus.ACTIVE, null)));

        // ANNUAL: 100.00 / 12 = 8.33
        assertEquals(new BigDecimal("8.33"),
                calculator.normalizeToMonthly(createSub("A", "100.00", "USD", BillingCycle.ANNUAL, null, SubscriptionStatus.ACTIVE, null)));
        assertEquals(new BigDecimal("100.00"),
                calculator.normalizeToYearly(createSub("A", "100.00", "USD", BillingCycle.ANNUAL, null, SubscriptionStatus.ACTIVE, null)));

        // CUSTOM_DAYS (45 days): 45.00 * 365.25 / (45 * 12) = 30.44
        assertEquals(new BigDecimal("30.44"),
                calculator.normalizeToMonthly(createSub("C", "45.00", "USD", BillingCycle.CUSTOM_DAYS, 45, SubscriptionStatus.ACTIVE, null)));
        assertEquals(new BigDecimal("365.25"),
                calculator.normalizeToYearly(createSub("C", "45.00", "USD", BillingCycle.CUSTOM_DAYS, 45, SubscriptionStatus.ACTIVE, null)));
    }

    @Test
    void handlesEmptyListCleanly() {
        BurnRateSummary summary = calculator.calculateSummary(List.of(), 14, today);
        assertEquals(new BigDecimal("0.00"), summary.getMonthlyBurnRate());
        assertEquals(new BigDecimal("0.00"), summary.getYearlyBurnRate());
        assertEquals(0, summary.getActiveCount());
        assertEquals(0, summary.getUpcomingRenewalsCount());
        assertFalse(summary.isMixedCurrencies());
    }

    @Test
    void handlesOnlyPausedAndCancelledSubscriptions() {
        Subscription paused = createSub("Paused", "20.00", "USD", BillingCycle.MONTHLY, null, SubscriptionStatus.PAUSED, null);
        Subscription cancelled = createSub("Cancelled", "120.00", "USD", BillingCycle.ANNUAL, null, SubscriptionStatus.CANCELLED, null);

        BurnRateSummary summary = calculator.calculateSummary(List.of(paused, cancelled), 14, today);
        assertEquals(new BigDecimal("0.00"), summary.getMonthlyBurnRate());
        assertEquals(new BigDecimal("0.00"), summary.getYearlyBurnRate());
        assertEquals(0, summary.getActiveCount());
        assertEquals(2, summary.getPausedOrCancelledCount());
        assertEquals(new BigDecimal("30.00"), summary.getPotentialMonthlySavings());
    }

    @Test
    void excludesExpiredEndDatesAndDetectsMixedCurrencies() {
        Subscription activeUsd1 = createSub("S1", "10.00", "USD", BillingCycle.MONTHLY, null, SubscriptionStatus.ACTIVE, null);
        Subscription activeUsd2 = createSub("S2", "15.00", "USD", BillingCycle.MONTHLY, null, SubscriptionStatus.ACTIVE, null);
        Subscription activeEur = createSub("S3", "50.00", "EUR", BillingCycle.MONTHLY, null, SubscriptionStatus.ACTIVE, null);
        Subscription expiredUsd = createSub("S4", "99.00", "USD", BillingCycle.MONTHLY, null, SubscriptionStatus.ACTIVE, today.minusDays(1));

        BurnRateSummary summary = calculator.calculateSummary(List.of(activeUsd1, activeUsd2, activeEur, expiredUsd), 14, today);
        assertTrue(summary.isMixedCurrencies());
        assertEquals("USD", summary.getPrimaryCurrency());
        assertEquals(new BigDecimal("25.00"), summary.getMonthlyBurnRate());
        assertEquals(3, summary.getActiveCount());
        assertEquals(new BigDecimal("50.00"), summary.getCurrencyMonthlyBreakdown().get("EUR"));
    }
}
