package com.subtracker.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Resolves user-safe application data paths.
 */
public final class AppPaths {
    private static final String APP_DIR_NAME = ".subscription-tracker";
    private static final String DB_FILE_NAME = "subscriptions.db";

    private AppPaths() {
    }

    public static Path getAppDataDirectory() {
        String userHome = System.getProperty("user.home", ".");
        return Paths.get(userHome, APP_DIR_NAME);
    }

    public static Path getDatabasePath() {
        return getAppDataDirectory().resolve(DB_FILE_NAME);
    }

    public static Path ensureAppDataDirectoryExists() throws IOException {
        Path dir = getAppDataDirectory();
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
        return dir;
    }
}
