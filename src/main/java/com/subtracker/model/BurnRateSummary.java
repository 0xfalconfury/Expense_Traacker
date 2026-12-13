package com.subtracker.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Collections;
import java.util.Map;

/**
 * Aggregated burn-rate metrics, category totals, and upcoming cashflow forecast.
 */
public class BurnRateSummary {
    private final BigDecimal monthlyBurnRate;
    private final BigDecimal yearlyBurnRate;
    private final int upcomingRenewalsCount;
    private final BigDecimal upcomingRenewalsTotal;
    private final int pausedOrCancelledCount;
    private final BigDecimal potentialMonthlySavings;
    private final int activeCount;
    private final String primaryCurrency;
    private final boolean mixedCurrencies;
    private final Map<String, BigDecimal> currencyMonthlyBreakdown;
    private final Map<Category, BigDecimal> categoryMonthlySpend;
    private final Map<YearMonth, BigDecimal> monthlyForecast;

    public BurnRateSummary(
            BigDecimal monthlyBurnRate,
            BigDecimal yearlyBurnRate,
            int upcomingRenewalsCount,
            BigDecimal upcomingRenewalsTotal,
            int pausedOrCancelledCount,
            BigDecimal potentialMonthlySavings,
            int activeCount,
            String primaryCurrency,
            boolean mixedCurrencies,
            Map<String, BigDecimal> currencyMonthlyBreakdown,
            Map<Category, BigDecimal> categoryMonthlySpend,
            Map<YearMonth, BigDecimal> monthlyForecast) {
        this.monthlyBurnRate = monthlyBurnRate;
        this.yearlyBurnRate = yearlyBurnRate;
        this.upcomingRenewalsCount = upcomingRenewalsCount;
        this.upcomingRenewalsTotal = upcomingRenewalsTotal;
        this.pausedOrCancelledCount = pausedOrCancelledCount;
        this.potentialMonthlySavings = potentialMonthlySavings;
        this.activeCount = activeCount;
        this.primaryCurrency = primaryCurrency;
        this.mixedCurrencies = mixedCurrencies;
        this.currencyMonthlyBreakdown = currencyMonthlyBreakdown != null
                ? Collections.unmodifiableMap(currencyMonthlyBreakdown)
                : Collections.emptyMap();
        this.categoryMonthlySpend = categoryMonthlySpend != null
                ? Collections.unmodifiableMap(categoryMonthlySpend)
                : Collections.emptyMap();
        this.monthlyForecast = monthlyForecast != null
                ? Collections.unmodifiableMap(monthlyForecast)
                : Collections.emptyMap();
    }

    public BigDecimal getMonthlyBurnRate() {
        return monthlyBurnRate;
    }

    public BigDecimal getYearlyBurnRate() {
        return yearlyBurnRate;
    }

    public int getUpcomingRenewalsCount() {
        return upcomingRenewalsCount;
    }

    public BigDecimal getUpcomingRenewalsTotal() {
        return upcomingRenewalsTotal;
    }

    public int getPausedOrCancelledCount() {
        return pausedOrCancelledCount;
    }

    public BigDecimal getPotentialMonthlySavings() {
        return potentialMonthlySavings;
    }

    public int getActiveCount() {
        return activeCount;
    }

    public String getPrimaryCurrency() {
        return primaryCurrency;
    }

    public boolean isMixedCurrencies() {
        return mixedCurrencies;
    }

    public Map<String, BigDecimal> getCurrencyMonthlyBreakdown() {
        return currencyMonthlyBreakdown;
    }

    public Map<Category, BigDecimal> getCategoryMonthlySpend() {
        return categoryMonthlySpend;
    }

    public Map<YearMonth, BigDecimal> getMonthlyForecast() {
        return monthlyForecast;
    }
}
