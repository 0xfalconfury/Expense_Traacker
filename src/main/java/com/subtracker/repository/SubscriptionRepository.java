package com.subtracker.repository;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import com.subtracker.service.DatabaseService;
import com.subtracker.util.DateUtils;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQLite DAO for subscriptions with parameterized queries.
 */
public class SubscriptionRepository {

    private final DatabaseService databaseService;

    public SubscriptionRepository(DatabaseService databaseService) {
        this.databaseService = databaseService;
    }

    public Subscription insert(Subscription sub) throws SQLException {
        String sql = """
                INSERT INTO subscriptions (
                    name, amount, currency_code, billing_cycle, custom_interval_days,
                    start_date, end_date, trial_end_date, next_renewal_date,
                    category, payment_method, status, auto_renew, alert_lead_days, notes
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParameters(ps, sub);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    sub.setId(keys.getLong(1));
                }
            }
            return sub;
        }
    }

    public void insertBatch(List<Subscription> subscriptions) throws SQLException {
        if (subscriptions == null || subscriptions.isEmpty()) {
            return;
        }
        String sql = """
                INSERT INTO subscriptions (
                    name, amount, currency_code, billing_cycle, custom_interval_days,
                    start_date, end_date, trial_end_date, next_renewal_date,
                    category, payment_method, status, auto_renew, alert_lead_days, notes
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseService.getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                for (Subscription sub : subscriptions) {
                    bindParameters(ps, sub);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            sub.setId(keys.getLong(1));
                        }
                    }
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(previousAutoCommit);
            }
        }
    }

    public void update(Subscription sub) throws SQLException {
        if (sub.getId() == null) {
            throw new IllegalArgumentException("Cannot update subscription without an ID.");
        }
        String sql = """
                UPDATE subscriptions SET
                    name = ?, amount = ?, currency_code = ?, billing_cycle = ?, custom_interval_days = ?,
                    start_date = ?, end_date = ?, trial_end_date = ?, next_renewal_date = ?,
                    category = ?, payment_method = ?, status = ?, auto_renew = ?, alert_lead_days = ?, notes = ?
                WHERE id = ?
                """;
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParameters(ps, sub);
            ps.setLong(16, sub.getId());
            ps.executeUpdate();
        }
    }

    public void deleteById(long id) throws SQLException {
        String sql = "DELETE FROM subscriptions WHERE id = ?";
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    public void deleteAll() throws SQLException {
        String sql = "DELETE FROM subscriptions";
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.executeUpdate();
        }
    }

    public Optional<Subscription> findById(long id) throws SQLException {
        String sql = "SELECT * FROM subscriptions WHERE id = ?";
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    public List<Subscription> findAll() throws SQLException {
        String sql = "SELECT * FROM subscriptions ORDER BY next_renewal_date ASC, name COLLATE NOCASE ASC";
        List<Subscription> results = new ArrayList<>();
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
        }
        return results;
    }

    public List<Subscription> findFiltered(
            String searchQuery,
            SubscriptionStatus status,
            Category category,
            BillingCycle cycle) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM subscriptions WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        if (category != null) {
            sql.append(" AND category = ?");
            params.add(category.name());
        }
        if (cycle != null) {
            sql.append(" AND billing_cycle = ?");
            params.add(cycle.name());
        }
        if (searchQuery != null && !searchQuery.isBlank()) {
            String pattern = "%" + searchQuery.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(name) LIKE ? OR LOWER(category) LIKE ? OR LOWER(payment_method) LIKE ? OR LOWER(notes) LIKE ?)");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        sql.append(" ORDER BY next_renewal_date ASC, name COLLATE NOCASE ASC");

        List<Subscription> results = new ArrayList<>();
        try (Connection conn = databaseService.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        }
        return results;
    }

    private void bindParameters(PreparedStatement ps, Subscription sub) throws SQLException {
        ps.setString(1, sub.getName().trim());
        ps.setString(2, sub.getAmount().toPlainString());
        ps.setString(3, sub.getCurrencyCode());
        ps.setString(4, sub.getBillingCycle().name());
        if (sub.getCustomIntervalDays() != null) {
            ps.setInt(5, sub.getCustomIntervalDays());
        } else {
            ps.setNull(5, Types.INTEGER);
        }
        ps.setString(6, sub.getStartDate().format(DateUtils.ISO_DATE));
        ps.setString(7, sub.getEndDate() != null ? sub.getEndDate().format(DateUtils.ISO_DATE) : null);
        ps.setString(8, sub.getTrialEndDate() != null ? sub.getTrialEndDate().format(DateUtils.ISO_DATE) : null);
        ps.setString(9, sub.getNextRenewalDate() != null ? sub.getNextRenewalDate().format(DateUtils.ISO_DATE) : null);
        ps.setString(10, sub.getCategory().name());
        ps.setString(11, sub.getPaymentMethod().name());
        ps.setString(12, sub.getStatus().name());
        ps.setInt(13, sub.isAutoRenew() ? 1 : 0);
        ps.setInt(14, sub.getAlertLeadDays());
        ps.setString(15, sub.getNotes() != null ? sub.getNotes() : "");
    }

    private Subscription mapRow(ResultSet rs) throws SQLException {
        int customDaysRaw = rs.getInt("custom_interval_days");
        Integer customDays = rs.wasNull() ? null : customDaysRaw;

        return new Subscription(
                rs.getLong("id"),
                rs.getString("name"),
                new BigDecimal(rs.getString("amount")),
                rs.getString("currency_code"),
                BillingCycle.fromString(rs.getString("billing_cycle")),
                customDays,
                DateUtils.parseIsoOrNull(rs.getString("start_date")),
                DateUtils.parseIsoOrNull(rs.getString("end_date")),
                DateUtils.parseIsoOrNull(rs.getString("trial_end_date")),
                DateUtils.parseIsoOrNull(rs.getString("next_renewal_date")),
                Category.fromString(rs.getString("category")),
                PaymentMethod.fromString(rs.getString("payment_method")),
                SubscriptionStatus.fromString(rs.getString("status")),
                rs.getInt("auto_renew") == 1,
                rs.getInt("alert_lead_days"),
                rs.getString("notes")
        );
    }
}
