package com.subtracker.app;

/**
 * Non-Application launcher for IDE/fat-jar execution.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        SubscriptionTrackerApp.main(args);
    }
}
