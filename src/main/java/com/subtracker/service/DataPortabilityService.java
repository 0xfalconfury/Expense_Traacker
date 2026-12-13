package com.subtracker.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.subtracker.model.BillingCycle;
import com.subtracker.model.Category;
import com.subtracker.model.PaymentMethod;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import com.subtracker.util.DateUtils;
import com.subtracker.util.ValidationUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles RFC 4180 CSV and Jackson JSON export/import with row-level validation.
 */
public class DataPortabilityService {

    public record ImportResult(List<Subscription> imported, int skippedCount, List<String> errors) {
    }

    private static final String CSV_HEADER = String.join(",",
            "name", "amount", "currencyCode", "billingCycle", "customIntervalDays",
            "startDate", "endDate", "trialEndDate", "nextRenewalDate",
            "category", "paymentMethod", "status", "autoRenew", "alertLeadDays", "notes");

    private final ObjectMapper objectMapper;

    public DataPortabilityService() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
    }

    public void exportToJson(List<Subscription> subscriptions, Path target) throws IOException {
        objectMapper.writeValue(target.toFile(), subscriptions);
    }

    public ImportResult importFromJson(Path source) throws IOException {
        List<Subscription> rawList = objectMapper.readValue(source.toFile(), new TypeReference<>() {});
        List<Subscription> valid = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int skipped = 0;

        for (int i = 0; i < rawList.size(); i++) {
            Subscription sub = rawList.get(i);
            sub.setId(null);
            if (sub.getNextRenewalDate() == null && sub.getStartDate() != null) {
                sub.setNextRenewalDate(DateUtils.computeNextRenewalDate(
                        sub.getStartDate(),
                        sub.getBillingCycle(),
                        sub.getCustomIntervalDays(),
                        sub.isAutoRenew(),
                        LocalDate.now()));
            }
            List<String> rowErrors = ValidationUtils.validate(sub);
            if (rowErrors.isEmpty()) {
                valid.add(sub);
            } else {
                skipped++;
                errors.add("Item #" + (i + 1) + ": " + String.join("; ", rowErrors));
            }
        }
        return new ImportResult(valid, skipped, errors);
    }

    public void exportToCsv(List<Subscription> subscriptions, Path target) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append(CSV_HEADER).append("\n");
        for (Subscription s : subscriptions) {
            sb.append(escapeCsv(s.getName())).append(",")
                    .append(escapeCsv(s.getAmount() != null ? s.getAmount().toPlainString() : "0")).append(",")
                    .append(escapeCsv(s.getCurrencyCode())).append(",")
                    .append(escapeCsv(s.getBillingCycle().name())).append(",")
                    .append(escapeCsv(s.getCustomIntervalDays() != null ? String.valueOf(s.getCustomIntervalDays()) : "")).append(",")
                    .append(escapeCsv(s.getStartDate() != null ? s.getStartDate().toString() : "")).append(",")
                    .append(escapeCsv(s.getEndDate() != null ? s.getEndDate().toString() : "")).append(",")
                    .append(escapeCsv(s.getTrialEndDate() != null ? s.getTrialEndDate().toString() : "")).append(",")
                    .append(escapeCsv(s.getNextRenewalDate() != null ? s.getNextRenewalDate().toString() : "")).append(",")
                    .append(escapeCsv(s.getCategory().name())).append(",")
                    .append(escapeCsv(s.getPaymentMethod().name())).append(",")
                    .append(escapeCsv(s.getStatus().name())).append(",")
                    .append(escapeCsv(String.valueOf(s.isAutoRenew()))).append(",")
                    .append(escapeCsv(String.valueOf(s.getAlertLeadDays()))).append(",")
                    .append(escapeCsv(s.getNotes()))
                    .append("\n");
        }
        Files.writeString(target, sb.toString(), StandardCharsets.UTF_8);
    }

    public ImportResult importFromCsv(Path source) throws IOException {
        String content = Files.readString(source, StandardCharsets.UTF_8);
        List<List<String>> rows = parseCsv(content);
        List<Subscription> valid = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int skipped = 0;

        if (rows.isEmpty()) {
            return new ImportResult(valid, 0, errors);
        }

        int startRow = 0;
        List<String> firstRow = rows.get(0);
        if (!firstRow.isEmpty() && "name".equalsIgnoreCase(firstRow.get(0).trim())) {
            startRow = 1;
        }

        for (int i = startRow; i < rows.size(); i++) {
            List<String> cols = rows.get(i);
            if (cols.size() == 1 && cols.get(0).isBlank()) {
                continue;
            }
            try {
                if (cols.size() < 14) {
                    throw new IllegalArgumentException("Expected at least 14 columns, found " + cols.size());
                }
                String name = cols.get(0).trim();
                BigDecimal amount = ValidationUtils.parsePositiveAmount(cols.get(1));
                String currency = cols.get(2).trim();
                BillingCycle cycle = BillingCycle.fromString(cols.get(3));
                Integer customDays = cols.get(4).isBlank() ? null : Integer.parseInt(cols.get(4).trim());
                LocalDate startDate = DateUtils.parseIsoOrNull(cols.get(5));
                LocalDate endDate = DateUtils.parseIsoOrNull(cols.get(6));
                LocalDate trialEnd = DateUtils.parseIsoOrNull(cols.get(7));
                LocalDate nextRenewal = DateUtils.parseIsoOrNull(cols.get(8));
                Category category = Category.fromString(cols.get(9));
                PaymentMethod method = PaymentMethod.fromString(cols.get(10));
                SubscriptionStatus status = SubscriptionStatus.fromString(cols.get(11));
                boolean autoRenew = Boolean.parseBoolean(cols.get(12).trim());
                int leadDays = cols.get(13).isBlank() ? 7 : Integer.parseInt(cols.get(13).trim());
                String notes = cols.size() > 14 ? cols.get(14) : "";

                if (nextRenewal == null && startDate != null) {
                    nextRenewal = DateUtils.computeNextRenewalDate(startDate, cycle, customDays, autoRenew, LocalDate.now());
                }

                Subscription sub = new Subscription(
                        null, name, amount, currency, cycle, customDays,
                        startDate, endDate, trialEnd, nextRenewal,
                        category, method, status, autoRenew, leadDays, notes
                );
                ValidationUtils.validateOrThrow(sub);
                valid.add(sub);
            } catch (Exception e) {
                skipped++;
                errors.add("Row " + (i + 1) + ": " + e.getMessage());
            }
        }
        return new ImportResult(valid, skipped, errors);
    }

    static String escapeCsv(String field) {
        if (field == null) {
            return "";
        }
        boolean needsQuotes = field.contains(",") || field.contains("\"")
                || field.contains("\n") || field.contains("\r");
        if (!needsQuotes) {
            return field;
        }
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }

    static List<List<String>> parseCsv(String content) {
        List<List<String>> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        currentField.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    currentField.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    currentRow.add(currentField.toString());
                    currentField.setLength(0);
                } else if (c == '\r') {
                    // ignore CR, handle on LF
                } else if (c == '\n') {
                    currentRow.add(currentField.toString());
                    rows.add(currentRow);
                    currentRow = new ArrayList<>();
                    currentField.setLength(0);
                } else {
                    currentField.append(c);
                }
            }
        }
        if (currentField.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(currentField.toString());
            rows.add(currentRow);
        }
        return rows;
    }
}
