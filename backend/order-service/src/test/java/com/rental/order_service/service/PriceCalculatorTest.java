package com.rental.order_service.service;

import com.rental.order_service.enums.*;
import com.rental.order_service.exception.InvalidRentalPeriodException;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class PriceCalculatorTest {
    private final PriceCalculator calculator = new PriceCalculator();
    private final Instant start = Instant.parse("2030-01-01T10:00:00Z");

    @Test
    void roundsPartUnitsUp() {
        assertEquals(1, calculator.units(RentalType.DAILY, start, start.plus(Duration.ofHours(24))));
        assertEquals(2, calculator.units(RentalType.DAILY, start, start.plus(Duration.ofHours(25))));
        assertEquals(3, calculator.units(RentalType.HOURLY, start, start.plus(Duration.ofMinutes(121))));
    }

    @Test
    void rejectsEndBeforeStart() {
        assertThrows(InvalidRentalPeriodException.class,
                () -> calculator.units(RentalType.HOURLY, start, start.minusSeconds(1)));
    }

    @Test
    void finalStatusesCannotChange() {
        assertFalse(BookingStatus.CANCELLED.canChangeTo(BookingStatus.CONFIRMED));
        assertFalse(BookingStatus.PENDING.canChangeTo(BookingStatus.COMPLETED));
        assertTrue(BookingStatus.CONFIRMED.canChangeTo(BookingStatus.COMPLETED));
    }
}
