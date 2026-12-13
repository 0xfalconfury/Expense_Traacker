package com.subtracker.service;

import com.subtracker.util.AppPaths;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages SQLite database connections and schema initialization.
 */
public class DatabaseService {

    private final String jdbcUrl;
    private final boolean ensureAppDir;

    public DatabaseService() {
        Path dbPath = AppPaths.getDatabasePath().toAbsolutePath();
        this.jdbcUrl = "jdbc:sqlite:" + dbPath;
        this.ensureAppDir = true;
    }

    public DatabaseService(String jdbcUrl) {
        this.jdbcUrl = jdbcUrl;
        this.ensureAppDir = false;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    public void initialize() throws SQLException {
        if (ensureAppDir) {
            try {
                AppPaths.ensureAppDataDirectoryExists();
            } catch (IOException e) {
                throw new SQLException("Failed to create application data directory", e);
            }
        }

        String createTableSql = """
                CREATE TABLE IF NOT EXISTS subscriptions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    amount TEXT NOT NULL,
                    currency_code TEXT NOT NULL DEFAULT 'USD',
                    billing_cycle TEXT NOT NULL,
                    custom_interval_days INTEGER,
                    start_date TEXT NOT NULL,
                    end_date TEXT,
                    trial_end_date TEXT,
                    next_renewal_date TEXT,
                    category TEXT NOT NULL,
                    payment_method TEXT NOT NULL,
                    status TEXT NOT NULL,
                    auto_renew INTEGER NOT NULL DEFAULT 1,
                    alert_lead_days INTEGER NOT NULL DEFAULT 7,
                    notes TEXT NOT NULL DEFAULT ''
                );
                """;

        String idxStatus = "CREATE INDEX IF NOT EXISTS idx_subscriptions_status ON subscriptions(status);";
        String idxCategory = "CREATE INDEX IF NOT EXISTS idx_subscriptions_category ON subscriptions(category);";
        String idxRenewal = "CREATE INDEX IF NOT EXISTS idx_subscriptions_renewal ON subscriptions(next_renewal_date);";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSql);
            stmt.execute(idxStatus);
            stmt.execute(idxCategory);
            stmt.execute(idxRenewal);
        }
    }
}
