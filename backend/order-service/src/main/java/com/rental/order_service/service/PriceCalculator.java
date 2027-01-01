package com.rental.order_service.service;

import com.rental.order_service.client.VehiclePricing;
import com.rental.order_service.enums.RentalType;
import com.rental.order_service.exception.*;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.*;

@Component
public class PriceCalculator {
    /** Part units are charged as full units. */
    public long units(RentalType type, Instant start, Instant end) {
        if (!end.isAfter(start)) throw new InvalidRentalPeriodException("End time must be after start time");
        long unit = type.getHours() * 3600L;
        return (Duration.between(start, end).getSeconds() + unit - 1) / unit;
    }

    public BigDecimal unitPrice(RentalType type, VehiclePricing p) {
        BigDecimal price = switch (type) {
            case HOURLY -> p.getHourlyPrice();
            case DAILY -> p.getDailyPrice();
            case WEEKLY -> p.getWeeklyPrice();
            case MONTHLY -> p.getMonthlyPrice();
        };
        if (price == null) throw new InvalidRentalPeriodException("This vehicle does not offer the " + type + " plan");
        return price;
    }

    public void checkLimits(VehiclePricing p, Instant start, Instant end) {
        Duration d = Duration.between(start, end);
        if (p.getMinRentalHours() != null && d.compareTo(Duration.ofHours(p.getMinRentalHours())) < 0)
            throw new InvalidRentalPeriodException("Minimum rental is " + p.getMinRentalHours() + " hours");
        if (p.getMaxRentalHours() != null && d.compareTo(Duration.ofHours(p.getMaxRentalHours())) > 0)
            throw new InvalidRentalPeriodException("Maximum rental is " + p.getMaxRentalHours() + " hours");
    }
}
