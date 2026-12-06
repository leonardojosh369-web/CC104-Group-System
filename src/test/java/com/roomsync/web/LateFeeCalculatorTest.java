package com.roomsync.web;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LateFeeCalculatorTest {
    @Test void chargesOnePercentForEachOverdueDayWithoutCompounding() {
        var result = LateFeeCalculator.calculate(1000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-04"), List.of());
        assertEquals(1000, result.originalUnpaidAmount(), 0.001);
        assertEquals(3, result.overdueDays());
        assertEquals(10, result.dailyLateFee(), 0.001);
        assertEquals(30, result.accumulatedLateFee(), 0.001);
        assertEquals(1030, result.totalAmountDue(), 0.001);
    }

    @Test void partialPaymentReducesFutureDailyFeesButNotAlreadyAccruedFees() {
        var result = LateFeeCalculator.calculate(1000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-04"), List.of(
                        new LateFeeCalculator.PaymentEvent(LocalDate.parse("2026-12-03"), 500)));
        assertEquals(1000, result.originalUnpaidAmount(), 0.001);
        assertEquals(500, result.remainingUnpaidAmount(), 0.001);
        assertEquals(3, result.overdueDays());
        assertEquals(5, result.dailyLateFee(), 0.001);
        assertEquals(25, result.accumulatedLateFee(), 0.001);
        assertEquals(25, result.remainingLateFee(), 0.001);
        assertEquals(525, result.totalAmountDue(), 0.001);
    }

    @Test void paymentsMadeOnOrBeforeDueDateReduceOriginalUnpaidAmount() {
        var result = LateFeeCalculator.calculate(1000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-03"), List.of(
                        new LateFeeCalculator.PaymentEvent(LocalDate.parse("2026-12-01"), 200)));
        assertEquals(800, result.originalUnpaidAmount(), 0.001);
        assertEquals(16, result.accumulatedLateFee(), 0.001);
        assertEquals(8, result.dailyLateFee(), 0.001);
    }

    @Test void paymentCanCoverPrincipalAndAlreadyAccruedFees() {
        var result = LateFeeCalculator.calculate(1000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-03"), List.of(
                        new LateFeeCalculator.PaymentEvent(LocalDate.parse("2026-12-03"), 1020)));
        assertEquals(0, result.remainingUnpaidAmount(), 0.001);
        assertEquals(20, result.accumulatedLateFee(), 0.001);
        assertEquals(0, result.remainingLateFee(), 0.001);
        assertEquals(0, result.totalAmountDue(), 0.001);
    }

    @Test void noFeeIsChargedOnDueDateAndPaidPrincipalStopsFutureDailyFees() {
        var dueToday = LateFeeCalculator.calculate(1000, LocalDate.parse("2026-12-04"),
                LocalDate.parse("2026-12-04"), List.of());
        assertEquals(0, dueToday.overdueDays());
        assertEquals(0, dueToday.accumulatedLateFee(), 0.001);
        var paid = LateFeeCalculator.calculate(1000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-04"), List.of(
                        new LateFeeCalculator.PaymentEvent(LocalDate.parse("2026-12-02"), 1000)));
        assertEquals(3, paid.overdueDays());
        assertEquals(0, paid.dailyLateFee(), 0.001);
        assertEquals(10, paid.accumulatedLateFee(), 0.001);
        assertEquals(10, paid.remainingLateFee(), 0.001);
        assertEquals(10, paid.totalAmountDue(), 0.001);
    }
    @Test void repeatedCalculationForSameDateDoesNotAccrueTheSameDayTwice() {
        var first = LateFeeCalculator.calculate(5000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-06"), List.of());
        var second = LateFeeCalculator.calculate(5000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-06"), List.of());
        assertEquals(5, first.overdueDays());
        assertEquals(first.accumulatedLateFee(), second.accumulatedLateFee(), 0.001);
        assertEquals(250, second.accumulatedLateFee(), 0.001);
        assertEquals(5250, second.totalAmountDue(), 0.001);
    }

    @Test void paymentAfterAccrualReducesPrincipalAndFeesWithoutFeeCompounding() {
        var result = LateFeeCalculator.calculate(5000, LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-06"), List.of(
                        new LateFeeCalculator.PaymentEvent(LocalDate.parse("2026-12-04"), 2000)));
        // Dec 2-4: ₱50/day; then ₱3,000 principal accrues ₱30/day on Dec 5-6.
        assertEquals(5, result.overdueDays());
        assertEquals(3000, result.remainingUnpaidAmount(), 0.001);
        assertEquals(210, result.accumulatedLateFee(), 0.001);
        assertEquals(3210, result.totalAmountDue(), 0.001);
    }

}
