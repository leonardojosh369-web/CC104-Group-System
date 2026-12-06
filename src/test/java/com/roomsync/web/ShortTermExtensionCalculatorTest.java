package com.roomsync.web;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ShortTermExtensionCalculatorTest {
    @Test void calculatesChargeAndNewCheckoutDateFromRoomDailyRate() {
        var result = ShortTermExtensionCalculator.calculate(LocalDate.parse("2026-12-10"), 3, 500);
        assertEquals(3, result.additionalDays());
        assertEquals(500, result.dailyRate(), 0.001);
        assertEquals(1500, result.extensionCharge(), 0.001);
        assertEquals(LocalDate.parse("2026-12-10"), result.previousCheckout());
        assertEquals(LocalDate.parse("2026-12-13"), result.newCheckout());
    }

    @Test void rejectsZeroOrNegativeDaysAndInvalidRate() {
        assertThrows(IllegalArgumentException.class, () -> ShortTermExtensionCalculator.calculate(LocalDate.now(), 0, 500));
        assertThrows(IllegalArgumentException.class, () -> ShortTermExtensionCalculator.calculate(LocalDate.now(), -2, 500));
        assertThrows(IllegalArgumentException.class, () -> ShortTermExtensionCalculator.calculate(LocalDate.now(), 2, 0));
    }

    @Test void detectsOnlyOverlappingRoomReservationDates() {
        LocalDate oldCheckout = LocalDate.parse("2026-12-10");
        LocalDate newCheckout = LocalDate.parse("2026-12-13");
        assertTrue(ShortTermExtensionCalculator.conflicts(LocalDate.parse("2026-12-12"), LocalDate.parse("2026-12-15"), oldCheckout, newCheckout));
        assertFalse(ShortTermExtensionCalculator.conflicts(LocalDate.parse("2026-12-13"), LocalDate.parse("2026-12-15"), oldCheckout, newCheckout));
        assertFalse(ShortTermExtensionCalculator.conflicts(LocalDate.parse("2026-12-05"), oldCheckout, oldCheckout, newCheckout));
    }
}
