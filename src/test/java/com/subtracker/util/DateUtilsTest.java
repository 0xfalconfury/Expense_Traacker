package com.subtracker.util;

import com.subtracker.model.BillingCycle;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DateUtilsTest {

    @Test
    void clampsMonthEndDatesAcrossFebruaryAndPreservesAnchorDay() {
        LocalDate jan31 = LocalDate.of(2026, 1, 31);
        assertEquals(LocalDate.of(2026, 2, 28), DateUtils.addCycles(jan31, BillingCycle.MONTHLY, null, 1));
        assertEquals(LocalDate.of(2026, 3, 31), DateUtils.addCycles(jan31, BillingCycle.MONTHLY, null, 2));
        assertEquals(LocalDate.of(2026, 4, 30), DateUtils.addCycles(jan31, BillingCycle.MONTHLY, null, 3));

        // Leap year Feb 2028
        LocalDate jan31_2028 = LocalDate.of(2028, 1, 31);
        assertEquals(LocalDate.of(2028, 2, 29), DateUtils.addCycles(jan31_2028, BillingCycle.MONTHLY, null, 1));
    }

    @Test
    void handlesLeapDayAnnualRenewalsAcrossNonLeapAndLeapYears() {
        LocalDate leapStart = LocalDate.of(2024, 2, 29);
        assertEquals(LocalDate.of(2025, 2, 28), DateUtils.addCycles(leapStart, BillingCycle.ANNUAL, null, 1));
        assertEquals(LocalDate.of(2026, 2, 28), DateUtils.addCycles(leapStart, BillingCycle.ANNUAL, null, 2));
        assertEquals(LocalDate.of(2027, 2, 28), DateUtils.addCycles(leapStart, BillingCycle.ANNUAL, null, 3));
        assertEquals(LocalDate.of(2028, 2, 29), DateUtils.addCycles(leapStart, BillingCycle.ANNUAL, null, 4));
    }

    @Test
    void computesNextRenewalForPastStartDatesBasedOnAutoRenew() {
        LocalDate pastStart = LocalDate.of(2026, 1, 15);
        LocalDate today = LocalDate.of(2026, 6, 10);

        LocalDate autoNext = DateUtils.computeNextRenewalDate(pastStart, BillingCycle.MONTHLY, null, true, today);
        assertEquals(LocalDate.of(2026, 6, 15), autoNext);

        LocalDate manualOverdue = DateUtils.computeNextRenewalDate(pastStart, BillingCycle.MONTHLY, null, false, today);
        assertEquals(pastStart, manualOverdue);
    }
}
