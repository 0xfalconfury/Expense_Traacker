package com.subtracker.model;

/**
 * Expense categories for grouping and charting subscriptions.
 */
public enum Category {
    STREAMING("Streaming"),
    CLOUD_DEV("Cloud & Dev"),
    UTILITIES("Utilities"),
    FITNESS("Fitness"),
    PRODUCTIVITY("Productivity"),
    INSURANCE("Insurance"),
    EDUCATION("Education"),
    OTHER("Other");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }

    public static Category fromString(String value) {
        if (value == null || value.isBlank()) {
            return OTHER;
        }
        String trimmed = value.trim();
        for (Category category : values()) {
            if (category.name().equalsIgnoreCase(trimmed) || category.displayName.equalsIgnoreCase(trimmed)) {
                return category;
            }
        }
        return OTHER;
    }
}
