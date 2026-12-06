package com.roomsync.web;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/**
 * Simple, non-compounding late fee calculator for long-term rental invoices.
 * Each overdue day accrues 1% of unpaid principal at the start of that day.
 * A payment made during the day is applied to principal first, then to fees
 * already accrued. Previously accrued fees never themselves earn a fee.
 */
public final class LateFeeCalculator {
    public static final double DAILY_RATE = 0.01;

    private LateFeeCalculator() {}

    public record PaymentEvent(LocalDate date, double amount) {}
    public record Summary(double originalUnpaidAmount, double remainingUnpaidAmount,
                          long overdueDays, double dailyLateFee,
                          double accumulatedLateFee, double remainingLateFee,
                          double totalAmountDue) {}

    public static Summary calculate(double amountDue, LocalDate dueDate,
                                    LocalDate today, List<PaymentEvent> payments) {
        double principal = Math.max(0, amountDue);
        if (dueDate == null || today == null || !today.isAfter(dueDate)) {
            return new Summary(roundPeso(principal), roundPeso(principal), 0, 0, 0, 0, roundPeso(principal));
        }

        List<PaymentEvent> events = payments == null ? List.of() : payments.stream()
                .filter(p -> p != null && p.date() != null && p.amount() > 0)
                .sorted(Comparator.comparing(PaymentEvent::date)).toList();

        // Payments made on/before the due date reduce principal before accrual starts.
        int eventIndex = 0;
        while (eventIndex < events.size() && !events.get(eventIndex).date().isAfter(dueDate)) {
            principal = Math.max(0, principal - events.get(eventIndex).amount());
            eventIndex++;
        }
        double originalUnpaid = principal;
        double accruedFees = 0;
        double remainingFees = 0;
        long overdueDays = 0;
        LocalDate day = dueDate.plusDays(1);

        while (!day.isAfter(today) && (principal > 0.000001 || remainingFees > 0.000001)) {
            // Accrue today's fee against principal at the start of the overdue day.
            if (principal > 0.000001) {
                double todayFee = roundPeso(principal * DAILY_RATE);
                accruedFees = roundPeso(accruedFees + todayFee);
                remainingFees = roundPeso(remainingFees + todayFee);
            }
            overdueDays++;

            // Payments dated today reduce principal first, then accrued fees.
            while (eventIndex < events.size() && events.get(eventIndex).date().equals(day)) {
                double payment = events.get(eventIndex).amount();
                double principalPayment = Math.min(principal, payment);
                principal = Math.max(0, principal - principalPayment);
                double feePayment = payment - principalPayment;
                remainingFees = Math.max(0, roundPeso(remainingFees - feePayment));
                eventIndex++;
            }
            day = day.plusDays(1);
        }

        double nextDailyFee = principal > 0.000001 ? roundPeso(principal * DAILY_RATE) : 0;
        double totalDue = roundPeso(principal + remainingFees);
        return new Summary(roundPeso(originalUnpaid), roundPeso(principal), overdueDays,
                nextDailyFee, roundPeso(accruedFees), roundPeso(remainingFees), totalDue);
    }

    private static double roundPeso(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }
}
