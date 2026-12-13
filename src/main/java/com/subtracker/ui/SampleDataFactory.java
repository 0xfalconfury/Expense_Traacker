package com.subtracker.ui;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Generates realistic sample subscriptions for immediate dashboard and alert testing.
 */
public final class SampleDataFactory {

    private SampleDataFactory() {
    }

    public static List<Subscription> createSampleSubscriptions(LocalDate today) {
        return List.of(
                new Subscription(null, "Netflix Premium", new BigDecimal("22.99"), "USD",
                        BillingCycle.MONTHLY, null, today.minusMonths(4), null, null, today.plusDays(2),
                        Category.STREAMING, PaymentMethod.CREDIT_CARD, SubscriptionStatus.ACTIVE, true, 7,
                        "4K family plan"),
                new Subscription(null, "JetBrains All Products", new BigDecimal("289.00"), "USD",
                        BillingCycle.ANNUAL, null, today.minusMonths(11), null, null, today.plusDays(12),
                        Category.CLOUD_DEV, PaymentMethod.CREDIT_CARD, SubscriptionStatus.ACTIVE, true, 14,
                        "Annual IDE license"),
                new Subscription(null, "AWS Personal Lab", new BigDecimal("34.50"), "USD",
                        BillingCycle.MONTHLY, null, today.minusMonths(6), null, null, today,
                        Category.CLOUD_DEV, PaymentMethod.CREDIT_CARD, SubscriptionStatus.ACTIVE, true, 7,
                        "EC2 + S3 sandbox"),
                new Subscription(null, "Equinox Gym", new BigDecimal("45.00"), "USD",
                        BillingCycle.BIWEEKLY, null, today.minusMonths(2), null, null, today.plusDays(5),
                        Category.FITNESS, PaymentMethod.DEBIT_CARD, SubscriptionStatus.ACTIVE, true, 5,
                        "Bi-weekly membership"),
                new Subscription(null, "Notion Plus (Trial)", new BigDecimal("10.00"), "USD",
                        BillingCycle.MONTHLY, null, today.minusDays(10), null, today.plusDays(4), today.plusDays(4),
                        Category.PRODUCTIVITY, PaymentMethod.PAYPAL, SubscriptionStatus.TRIAL, true, 7,
                        "Evaluate before trial converts"),
                new Subscription(null, "Home Fiber Internet", new BigDecimal("65.00"), "USD",
                        BillingCycle.MONTHLY, null, today.minusMonths(12), null, null, today.minusDays(2),
                        Category.UTILITIES, PaymentMethod.BANK_TRANSFER, SubscriptionStatus.ACTIVE, false, 7,
                        "Manual payment required"),
                new Subscription(null, "Coursera Plus", new BigDecimal("59.00"), "USD",
                        BillingCycle.MONTHLY, null, today.minusMonths(3), null, null, today.plusDays(18),
                        Category.EDUCATION, PaymentMethod.CREDIT_CARD, SubscriptionStatus.PAUSED, false, 7,
                        "Paused until next semester"),
                new Subscription(null, "Adobe Creative Cloud", new BigDecimal("54.99"), "USD",
                        BillingCycle.MONTHLY, null, today.minusMonths(8), null, null, today.plusDays(20),
                        Category.PRODUCTIVITY, PaymentMethod.CREDIT_CARD, SubscriptionStatus.CANCELLED, false, 7,
                        "Cancelled after project"),
                new Subscription(null, "Renters Insurance", new BigDecimal("96.00"), "USD",
                        BillingCycle.SEMI_ANNUAL, null, today.minusMonths(5), null, null, today.plusDays(25),
                        Category.INSURANCE, PaymentMethod.BANK_TRANSFER, SubscriptionStatus.ACTIVE, true, 14,
                        "Semi-annual policy")
        );
    }
}
