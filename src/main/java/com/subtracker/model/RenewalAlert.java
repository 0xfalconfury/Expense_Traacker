package com.subtracker.model;

import java.time.LocalDate;

/**
 * Represents a renewal or trial-ending alert for a subscription.
 */
public class RenewalAlert {

    public enum Urgency {
        OVERDUE("Overdue"),
        DUE_TODAY("Due Today"),
        TRIAL_ENDING("Trial Ending"),
        DUE_SOON("Due Soon");

        private final String label;

        Urgency(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final Subscription subscription;
    private final LocalDate dueDate;
    private final long daysUntilDue;
    private final Urgency urgency;
    private final String message;

    public RenewalAlert(Subscription subscription, LocalDate dueDate, long daysUntilDue, Urgency urgency, String message) {
        this.subscription = subscription;
        this.dueDate = dueDate;
        this.daysUntilDue = daysUntilDue;
        this.urgency = urgency;
        this.message = message;
    }

    public Subscription getSubscription() {
        return subscription;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public long getDaysUntilDue() {
        return daysUntilDue;
    }

    public Urgency getUrgency() {
        return urgency;
    }

    public String getMessage() {
        return message;
    }
}
