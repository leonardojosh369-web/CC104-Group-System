package com.roomsync.web;

import java.time.LocalDate;

/** Pure calculation helpers for extending a short-term rental. */
public final class ShortTermExtensionCalculator {
    private ShortTermExtensionCalculator() {}

    public record Summary(int additionalDays, double dailyRate, double extensionCharge,
                          LocalDate previousCheckout, LocalDate newCheckout) {}

    public static Summary calculate(LocalDate previousCheckout, int additionalDays, double dailyRate) {
        if (previousCheckout == null) throw new IllegalArgumentException("A valid current checkout date is required");
        if (additionalDays <= 0) throw new IllegalArgumentException("Additional days must be greater than zero");
        if (!Double.isFinite(dailyRate) || dailyRate <= 0) throw new IllegalArgumentException("Daily rate must be greater than zero");
        double charge = Math.round(dailyRate * additionalDays * 100.0) / 100.0;
        return new Summary(additionalDays, dailyRate, charge, previousCheckout,
                previousCheckout.plusDays(additionalDays));
    }

    /** Rental date ranges are half-open: [start, end). */
    public static boolean conflicts(LocalDate reservationStart, LocalDate reservationEnd,
                                    LocalDate previousCheckout, LocalDate proposedCheckout) {
        if (reservationStart == null || reservationEnd == null || previousCheckout == null || proposedCheckout == null)
            return false;
        return reservationStart.isBefore(proposedCheckout) && reservationEnd.isAfter(previousCheckout);
    }
}
