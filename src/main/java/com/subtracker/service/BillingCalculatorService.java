package com.subtracker.service;

import com.subtracker.model.BillingCycle;
import com.subtracker.model.BurnRateSummary;
import com.subtracker.model.Category;
import com.subtracker.model.Subscription;
import com.subtracker.model.SubscriptionStatus;
import com.subtracker.util.DateUtils;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes normalized monthly/yearly burn rates, category totals,
 * cashflow forecasts, and renewal state transitions using BigDecimal precision.
 */
public class BillingCalculatorService {

    private static final MathContext MC = MathContext.DECIMAL64;
    private static final int CALC_SCALE = 4;
    private static final int MONEY_SCALE = 2;

    private static final BigDecimal WEEKS_PER_YEAR = new BigDecimal("52");
    private static final BigDecimal BIWEEKS_PER_YEAR = new BigDecimal("26");
    private static final BigDecimal MONTHS_PER_YEAR = new BigDecimal("12");
    private static final BigDecimal QUARTERS_PER_YEAR = new BigDecimal("4");
    private static final BigDecimal SEMI_ANNUALS_PER_YEAR = new BigDecimal("2");
    private static final BigDecimal THREE = new BigDecimal("3");
    private static final BigDecimal SIX = new BigDecimal("6");
    private static final BigDecimal DAYS_PER_YEAR = new BigDecimal("365.25");

    /**
     * Normalizes a subscription's billing amount to an equivalent monthly spend.
     * Custom day intervals use 365.25 days/year divided by 12 months.
     */
    public BigDecimal normalizeToMonthly(Subscription sub) {
        if (sub == null || sub.getAmount() == null || sub.getAmount().signum() <= 0) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal amount = sub.getAmount();
        BillingCycle cycle = sub.getBillingCycle() != null ? sub.getBillingCycle() : BillingCycle.MONTHLY;

        BigDecimal raw = switch (cycle) {
            case WEEKLY -> amount.multiply(WEEKS_PER_YEAR, MC).divide(MONTHS_PER_YEAR, CALC_SCALE, RoundingMode.HALF_UP);
            case BIWEEKLY -> amount.multiply(BIWEEKS_PER_YEAR, MC).divide(MONTHS_PER_YEAR, CALC_SCALE, RoundingMode.HALF_UP);
            case MONTHLY -> amount;
            case QUARTERLY -> amount.divide(THREE, CALC_SCALE, RoundingMode.HALF_UP);
            case SEMI_ANNUAL -> amount.divide(SIX, CALC_SCALE, RoundingMode.HALF_UP);
            case ANNUAL -> amount.divide(MONTHS_PER_YEAR, CALC_SCALE, RoundingMode.HALF_UP);
            case CUSTOM_DAYS -> {
                int days = (sub.getCustomIntervalDays() != null && sub.getCustomIntervalDays() > 0)
                        ? sub.getCustomIntervalDays()
                        : 30;
                BigDecimal denom = BigDecimal.valueOf(days).multiply(MONTHS_PER_YEAR, MC);
                yield amount.multiply(DAYS_PER_YEAR, MC).divide(denom, CALC_SCALE, RoundingMode.HALF_UP);
            }
        };
        return raw.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Normalizes a subscription's billing amount to an equivalent yearly spend.
     */
    public BigDecimal normalizeToYearly(Subscription sub) {
        if (sub == null || sub.getAmount() == null || sub.getAmount().signum() <= 0) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal amount = sub.getAmount();
        BillingCycle cycle = sub.getBillingCycle() != null ? sub.getBillingCycle() : BillingCycle.MONTHLY;

        BigDecimal raw = switch (cycle) {
            case WEEKLY -> amount.multiply(WEEKS_PER_YEAR, MC);
            case BIWEEKLY -> amount.multiply(BIWEEKS_PER_YEAR, MC);
            case MONTHLY -> amount.multiply(MONTHS_PER_YEAR, MC);
            case QUARTERLY -> amount.multiply(QUARTERS_PER_YEAR, MC);
            case SEMI_ANNUAL -> amount.multiply(SEMI_ANNUALS_PER_YEAR, MC);
            case ANNUAL -> amount;
            case CUSTOM_DAYS -> {
                int days = (sub.getCustomIntervalDays() != null && sub.getCustomIntervalDays() > 0)
                        ? sub.getCustomIntervalDays()
                        : 30;
                yield amount.multiply(DAYS_PER_YEAR, MC).divide(BigDecimal.valueOf(days), CALC_SCALE, RoundingMode.HALF_UP);
            }
        };
        return raw.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Determines the effective status of a subscription on {@code today},
     * accounting for expired end dates and active trial windows.
     */
    public SubscriptionStatus resolveEffectiveStatus(Subscription sub, LocalDate today) {
        if (sub.getStatus() == SubscriptionStatus.PAUSED
                || sub.getStatus() == SubscriptionStatus.CANCELLED
                || sub.getStatus() == SubscriptionStatus.EXPIRED) {
            return sub.getStatus();
        }
        if (sub.getEndDate() != null && sub.getEndDate().isBefore(today)) {
            return SubscriptionStatus.EXPIRED;
        }
        if (sub.getTrialEndDate() != null && !sub.getTrialEndDate().isBefore(today)) {
            return SubscriptionStatus.TRIAL;
        }
        return SubscriptionStatus.ACTIVE;
    }

    /**
     * Advances the subscription's next renewal date by one billing cycle (recording payment).
     */
    public void markAsPaid(Subscription sub, LocalDate today) {
        LocalDate baseDate = sub.getNextRenewalDate() != null ? sub.getNextRenewalDate() : sub.getStartDate();
        int anchorDay = sub.getStartDate() != null ? sub.getStartDate().getDayOfMonth() : baseDate.getDayOfMonth();
        LocalDate next = DateUtils.advanceOneCycle(baseDate, anchorDay, sub.getBillingCycle(), sub.getCustomIntervalDays());
        while (next.isBefore(today) && sub.isAutoRenew()) {
            next = DateUtils.advanceOneCycle(next, anchorDay, sub.getBillingCycle(), sub.getCustomIntervalDays());
        }
        sub.setNextRenewalDate(next);

        if (sub.getStatus() == SubscriptionStatus.TRIAL
                && (sub.getTrialEndDate() == null || !today.isBefore(sub.getTrialEndDate()))) {
            sub.setStatus(SubscriptionStatus.ACTIVE);
        }
        if (sub.getEndDate() != null && next.isAfter(sub.getEndDate())) {
            sub.setStatus(SubscriptionStatus.EXPIRED);
        }
    }

    /**
     * Computes full burn-rate summary, category breakdown, and 6-month cashflow forecast.
     */
    public BurnRateSummary calculateSummary(List<Subscription> subscriptions, int upcomingWindowDays, LocalDate today) {
        Map<String, BigDecimal> currencyMonthly = new LinkedHashMap<>();
        Map<String, Integer> currencyCounts = new LinkedHashMap<>();

        int activeCount = 0;
        int pausedOrCancelledCount = 0;

        for (Subscription sub : subscriptions) {
            SubscriptionStatus effective = resolveEffectiveStatus(sub, today);
            if (effective.isBillable()) {
                activeCount++;
                String code = sub.getCurrencyCode();
                currencyCounts.merge(code, 1, Integer::sum);
                currencyMonthly.merge(code, normalizeToMonthly(sub), BigDecimal::add);
            } else if (effective == SubscriptionStatus.PAUSED || effective == SubscriptionStatus.CANCELLED) {
                pausedOrCancelledCount++;
            }
        }

        String primaryCurrency = currencyCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("USD");
        boolean mixedCurrencies = currencyCounts.size() > 1;

        BigDecimal monthlyBurn = BigDecimal.ZERO;
        BigDecimal yearlyBurn = BigDecimal.ZERO;
        BigDecimal potentialSavings = BigDecimal.ZERO;
        int upcomingCount = 0;
        BigDecimal upcomingTotal = BigDecimal.ZERO;

        Map<Category, BigDecimal> categorySpend = new EnumMap<>(Category.class);
        for (Category cat : Category.values()) {
            categorySpend.put(cat, BigDecimal.ZERO);
        }

        Map<YearMonth, BigDecimal> forecast = new LinkedHashMap<>();
        YearMonth startYm = YearMonth.from(today);
        for (int i = 0; i < 6; i++) {
            forecast.put(startYm.plusMonths(i), BigDecimal.ZERO);
        }

        LocalDate windowEnd = today.plusDays(Math.max(0, upcomingWindowDays));
        LocalDate forecastEnd = startYm.plusMonths(5).atEndOfMonth();

        for (Subscription sub : subscriptions) {
            SubscriptionStatus effective = resolveEffectiveStatus(sub, today);
            boolean matchesPrimary = primaryCurrency.equalsIgnoreCase(sub.getCurrencyCode());

            if (effective.isBillable()) {
                if (matchesPrimary) {
                    monthlyBurn = monthlyBurn.add(normalizeToMonthly(sub));
                    yearlyBurn = yearlyBurn.add(normalizeToYearly(sub));
                    categorySpend.merge(sub.getCategory(), normalizeToMonthly(sub), BigDecimal::add);

                    LocalDate renewal = sub.getNextRenewalDate();
                    if (renewal != null && !renewal.isBefore(today) && !renewal.isAfter(windowEnd)) {
                        upcomingCount++;
                        upcomingTotal = upcomingTotal.add(sub.getAmount());
                    }

                    accumulateForecast(sub, today, forecastEnd, forecast);
                }
            } else if (effective == SubscriptionStatus.PAUSED || effective == SubscriptionStatus.CANCELLED) {
                if (matchesPrimary || !mixedCurrencies) {
                    potentialSavings = potentialSavings.add(normalizeToMonthly(sub));
                }
            }
        }

        return new BurnRateSummary(
                monthlyBurn.setScale(MONEY_SCALE, RoundingMode.HALF_UP),
                yearlyBurn.setScale(MONEY_SCALE, RoundingMode.HALF_UP),
                upcomingCount,
                upcomingTotal.setScale(MONEY_SCALE, RoundingMode.HALF_UP),
                pausedOrCancelledCount,
                potentialSavings.setScale(MONEY_SCALE, RoundingMode.HALF_UP),
                activeCount,
                primaryCurrency,
                mixedCurrencies,
                currencyMonthly,
                categorySpend,
                forecast
        );
    }

    private void accumulateForecast(
            Subscription sub,
            LocalDate today,
            LocalDate forecastEnd,
            Map<YearMonth, BigDecimal> forecast) {
        LocalDate cursor = sub.getNextRenewalDate() != null ? sub.getNextRenewalDate() : sub.getStartDate();
        if (cursor == null) {
            return;
        }
        int anchorDay = sub.getStartDate() != null ? sub.getStartDate().getDayOfMonth() : cursor.getDayOfMonth();
        while (cursor.isBefore(today)) {
            cursor = DateUtils.advanceOneCycle(cursor, anchorDay, sub.getBillingCycle(), sub.getCustomIntervalDays());
        }
        int guard = 0;
        while (!cursor.isAfter(forecastEnd) && guard < 400) {
            if (sub.getEndDate() != null && cursor.isAfter(sub.getEndDate())) {
                break;
            }
            YearMonth ym = YearMonth.from(cursor);
            if (forecast.containsKey(ym)) {
                forecast.merge(ym, sub.getAmount(), BigDecimal::add);
            }
            cursor = DateUtils.advanceOneCycle(cursor, anchorDay, sub.getBillingCycle(), sub.getCustomIntervalDays());
            guard++;
        }
    }
}
