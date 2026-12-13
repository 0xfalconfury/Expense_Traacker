package com.subtracker.service;

import com.subtracker.model.RenewalAlert;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Evaluates active and trial subscriptions to produce prioritized renewal alerts.
 */
public class RenewalAlertService {

    private final BillingCalculatorService calculatorService;

    public RenewalAlertService(BillingCalculatorService calculatorService) {
        this.calculatorService = calculatorService;
    }

    public List<RenewalAlert> evaluateAlerts(
            List<Subscription> subscriptions,
            int lookaheadWindowDays,
            LocalDate today) {
        List<RenewalAlert> alerts = new ArrayList<>();
        if (subscriptions == null || subscriptions.isEmpty()) {
            return alerts;
        }

        for (Subscription sub : subscriptions) {
            SubscriptionStatus effective = calculatorService.resolveEffectiveStatus(sub, today);
            if (!effective.isBillable()) {
                continue;
            }

            int effectiveWindow = Math.max(sub.getAlertLeadDays(), Math.max(0, lookaheadWindowDays));
            LocalDate renewalDate = sub.getNextRenewalDate();
            LocalDate trialEnd = sub.getTrialEndDate();

            if (renewalDate != null && renewalDate.isBefore(today)) {
                long overdueDays = ChronoUnit.DAYS.between(renewalDate, today);
                String msg = String.format("%s is overdue by %d day%s",
                        sub.getName(), overdueDays, overdueDays == 1 ? "" : "s");
                alerts.add(new RenewalAlert(sub, renewalDate, -overdueDays, RenewalAlert.Urgency.OVERDUE, msg));
            } else if (renewalDate != null && renewalDate.equals(today)) {
                alerts.add(new RenewalAlert(sub, renewalDate, 0, RenewalAlert.Urgency.DUE_TODAY,
                        sub.getName() + " renews today"));
            } else if (trialEnd != null && !trialEnd.isBefore(today)
                    && ChronoUnit.DAYS.between(today, trialEnd) <= effectiveWindow) {
                long days = ChronoUnit.DAYS.between(today, trialEnd);
                String msg = days == 0
                        ? sub.getName() + " trial ends today"
                        : String.format("%s trial ends in %d day%s", sub.getName(), days, days == 1 ? "" : "s");
                alerts.add(new RenewalAlert(sub, trialEnd, days, RenewalAlert.Urgency.TRIAL_ENDING, msg));
            } else if (renewalDate != null) {
                long days = ChronoUnit.DAYS.between(today, renewalDate);
                if (days <= effectiveWindow) {
                    String msg = String.format("%s renews in %d day%s",
                            sub.getName(), days, days == 1 ? "" : "s");
                    alerts.add(new RenewalAlert(sub, renewalDate, days, RenewalAlert.Urgency.DUE_SOON, msg));
                }
            }
        }

        alerts.sort(Comparator
                .comparing((RenewalAlert a) -> a.getUrgency().ordinal())
                .thenComparingLong(RenewalAlert::getDaysUntilDue));
        return alerts;
    }
}
