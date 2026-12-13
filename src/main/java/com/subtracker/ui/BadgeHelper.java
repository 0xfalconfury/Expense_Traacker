package com.subtracker.ui;

import com.subtracker.model.RenewalAlert;
import com.subtracker.model.SubscriptionStatus;
import javafx.scene.control.Label;

/**
 * Creates accessible, high-contrast status and urgency badges with text + symbol labels.
 */
public final class BadgeHelper {

    private BadgeHelper() {
    }

    public static Label createStatusBadge(SubscriptionStatus status) {
        String text = switch (status) {
            case ACTIVE -> "✓ ACTIVE";
            case TRIAL -> "◷ TRIAL";
            case PAUSED -> "⏸ PAUSED";
            case CANCELLED -> "✕ CANCELLED";
            case EXPIRED -> "■ EXPIRED";
        };
        Label label = new Label(text);
        label.getStyleClass().addAll("badge", "badge-" + status.name().toLowerCase());
        return label;
    }

    public static Label createUrgencyBadge(RenewalAlert.Urgency urgency) {
        String text = switch (urgency) {
            case OVERDUE -> "⚠ OVERDUE";
            case DUE_TODAY -> "● DUE TODAY";
            case TRIAL_ENDING -> "◷ TRIAL ENDING";
            case DUE_SOON -> "◷ DUE SOON";
        };
        Label label = new Label(text);
        label.getStyleClass().addAll("badge", "badge-" + urgency.name().toLowerCase().replace('_', '-'));
        return label;
    }
}
