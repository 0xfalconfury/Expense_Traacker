package com.subtracker.service;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.RenewalAlert;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RenewalAlertServiceTest {

    private final BillingCalculatorService calculator = new BillingCalculatorService();
    private final RenewalAlertService alertService = new RenewalAlertService(calculator);
    private final LocalDate today = LocalDate.of(2026, 6, 15);

    @Test
    void detectsOverdueDueTodayTrialEndingAndDueSoonInPriorityOrder() {
        Subscription overdue = new Subscription(1L, "Overdue Sub", new BigDecimal("10.00"), "USD",
                BillingCycle.MONTHLY, null, today.minusMonths(2), null, null, today.minusDays(3),
                Category.UTILITIES, PaymentMethod.BANK_TRANSFER, SubscriptionStatus.ACTIVE, false, 7, "");

        Subscription dueToday = new Subscription(2L, "Today Sub", new BigDecimal("15.00"), "USD",
                BillingCycle.MONTHLY, null, today.minusMonths(1), null, null, today,
                Category.STREAMING, PaymentMethod.CREDIT_CARD, SubscriptionStatus.ACTIVE, true, 7, "");

        Subscription trialEnding = new Subscription(3L, "Trial Sub", new BigDecimal("12.00"), "USD",
                BillingCycle.MONTHLY, null, today.minusDays(10), null, today.plusDays(3), today.plusDays(3),
                Category.PRODUCTIVITY, PaymentMethod.PAYPAL, SubscriptionStatus.TRIAL, true, 7, "");

        Subscription dueSoonIndividualLead = new Subscription(4L, "Annual Lead", new BigDecimal("120.00"), "USD",
                BillingCycle.ANNUAL, null, today.minusYears(1), null, null, today.plusDays(20),
                Category.CLOUD_DEV, PaymentMethod.CREDIT_CARD, SubscriptionStatus.ACTIVE, true, 30, "");

        Subscription paused = new Subscription(5L, "Paused Sub", new BigDecimal("9.00"), "USD",
                BillingCycle.MONTHLY, null, today.minusMonths(1), null, null, today,
                Category.FITNESS, PaymentMethod.DEBIT_CARD, SubscriptionStatus.PAUSED, false, 7, "");

        // Lookahead window is 7 days, but Annual Lead has alertLeadDays = 30
        List<RenewalAlert> alerts = alertService.evaluateAlerts(
                List.of(dueSoonIndividualLead, paused, trialEnding, dueToday, overdue), 7, today);

        assertEquals(4, alerts.size());
        assertEquals(RenewalAlert.Urgency.OVERDUE, alerts.get(0).getUrgency());
        assertEquals(RenewalAlert.Urgency.DUE_TODAY, alerts.get(1).getUrgency());
        assertEquals(RenewalAlert.Urgency.TRIAL_ENDING, alerts.get(2).getUrgency());
        assertEquals(RenewalAlert.Urgency.DUE_SOON, alerts.get(3).getUrgency());
        assertEquals("Annual Lead", alerts.get(3).getSubscription().getName());
    }
}
