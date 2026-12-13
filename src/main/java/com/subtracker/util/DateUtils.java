package com.subtracker.util;

import com.subtracker.model.BillingCycle;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Date arithmetic helpers for billing cycles, month-end clamping, and leap-year handling.
 */
public final class DateUtils {

    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    public static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    private DateUtils() {
    }

    /**
     * Advances a date by {@code cycleCount} billing cycles anchored to {@code startDate}
     * so that month-end days (e.g. Jan 31 -> Feb 28 -> Mar 31) and leap days (Feb 29)
     * are preserved whenever the target month supports them.
     */
    public static LocalDate addCycles(LocalDate startDate, BillingCycle cycle, Integer customIntervalDays, int cycleCount) {
        if (startDate == null) {
            throw new IllegalArgumentException("startDate must not be null");
        }
        if (cycleCount == 0) {
            return startDate;
        }
        return switch (cycle) {
            case WEEKLY -> startDate.plusWeeks(cycleCount);
            case BIWEEKLY -> startDate.plusWeeks(cycleCount * 2L);
            case MONTHLY -> clampDayInMonth(startDate.plusMonths(cycleCount), startDate.getDayOfMonth());
            case QUARTERLY -> clampDayInMonth(startDate.plusMonths(cycleCount * 3L), startDate.getDayOfMonth());
            case SEMI_ANNUAL -> clampDayInMonth(startDate.plusMonths(cycleCount * 6L), startDate.getDayOfMonth());
            case ANNUAL -> clampDayInMonth(startDate.plusYears(cycleCount), startDate.getDayOfMonth());
            case CUSTOM_DAYS -> {
                int days = (customIntervalDays != null && customIntervalDays > 0) ? customIntervalDays : 30;
                yield startDate.plusDays((long) days * cycleCount);
            }
        };
    }

    /**
     * Advances {@code currentDate} by exactly one billing cycle while respecting the original
     * {@code anchorDay} of month from the subscription's start date.
     */
    public static LocalDate advanceOneCycle(LocalDate currentDate, int anchorDay, BillingCycle cycle, Integer customIntervalDays) {
        if (currentDate == null) {
            throw new IllegalArgumentException("currentDate must not be null");
        }
        return switch (cycle) {
            case WEEKLY -> currentDate.plusWeeks(1);
            case BIWEEKLY -> currentDate.plusWeeks(2);
            case MONTHLY -> clampDayInMonth(currentDate.plusMonths(1), anchorDay);
            case QUARTERLY -> clampDayInMonth(currentDate.plusMonths(3), anchorDay);
            case SEMI_ANNUAL -> clampDayInMonth(currentDate.plusMonths(6), anchorDay);
            case ANNUAL -> clampDayInMonth(currentDate.plusYears(1), anchorDay);
            case CUSTOM_DAYS -> {
                int days = (customIntervalDays != null && customIntervalDays > 0) ? customIntervalDays : 30;
                yield currentDate.plusDays(days);
            }
        };
    }

    /**
     * Computes the next renewal date relative to {@code referenceDate}.
     * If {@code startDate} is on or after {@code referenceDate}, returns {@code startDate}.
     * If {@code autoRenew} is true and {@code startDate} is in the past, advances cycles until
     * the renewal date is on or after {@code referenceDate}.
     * If {@code autoRenew} is false and {@code startDate} is in the past, returns the first
     * cycle date (or {@code startDate} if not yet advanced) so overdue items are surfaced.
     */
    public static LocalDate computeNextRenewalDate(
            LocalDate startDate,
            BillingCycle cycle,
            Integer customIntervalDays,
            boolean autoRenew,
            LocalDate referenceDate) {
        if (startDate == null || referenceDate == null) {
            throw new IllegalArgumentException("Dates must not be null");
        }
        if (!startDate.isBefore(referenceDate)) {
            return startDate;
        }
        if (!autoRenew) {
            return startDate;
        }
        int cycleIndex = 1;
        LocalDate candidate = addCycles(startDate, cycle, customIntervalDays, cycleIndex);
        while (candidate.isBefore(referenceDate)) {
            cycleIndex++;
            candidate = addCycles(startDate, cycle, customIntervalDays, cycleIndex);
        }
        return candidate;
    }

    private static LocalDate clampDayInMonth(LocalDate targetMonthDate, int desiredDay) {
        YearMonth ym = YearMonth.from(targetMonthDate);
        int clampedDay = Math.min(Math.max(1, desiredDay), ym.lengthOfMonth());
        return ym.atDay(clampedDay);
    }

    public static String formatDisplay(LocalDate date) {
        return date != null ? date.format(DISPLAY_DATE) : "—";
    }

    public static LocalDate parseIsoOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), ISO_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid ISO date (expected YYYY-MM-DD): " + value, e);
        }
    }
}
