package com.rental.vehicle_service.dto;

import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.enums.CancellationPolicy;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class PricingDto {

    @DecimalMin(value = "0.01", message = "Hourly price must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Hourly price can have at most 8 digits and 2 decimals")
    private BigDecimal hourlyPrice;

    @DecimalMin(value = "0.01", message = "Daily price must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Daily price can have at most 8 digits and 2 decimals")
    private BigDecimal dailyPrice;

    @DecimalMin(value = "0.01", message = "Weekly price must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Weekly price can have at most 8 digits and 2 decimals")
    private BigDecimal weeklyPrice;

    @DecimalMin(value = "0.01", message = "Monthly price must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Monthly price can have at most 8 digits and 2 decimals")
    private BigDecimal monthlyPrice;

    @DecimalMin(value = "0.00", message = "Security deposit cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Security deposit can have at most 8 digits and 2 decimals")
    private BigDecimal securityDeposit;

    @Min(value = 1, message = "Included kilometres per day must be at least 1")
    @Max(value = 2000, message = "Included kilometres per day cannot be more than 2000")
    private Integer includedKmPerDay;

    @DecimalMin(value = "0.00", message = "Extra kilometre charge cannot be negative")
    @Digits(integer = 6, fraction = 2, message = "Extra kilometre charge can have at most 6 digits and 2 decimals")
    private BigDecimal extraKmCharge;

    @DecimalMin(value = "0.00", message = "Late return charge cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Late return charge can have at most 8 digits and 2 decimals")
    private BigDecimal lateReturnChargePerHour;

    @DecimalMin(value = "0.00", message = "Insurance charge cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Insurance charge can have at most 8 digits and 2 decimals")
    private BigDecimal insuranceChargePerDay;

    @Min(value = 1, message = "Minimum rental duration must be at least 1 hour")
    @Max(value = 8760, message = "Minimum rental duration cannot be more than 8760 hours")
    private Integer minRentalHours;

    @Min(value = 1, message = "Maximum rental duration must be at least 1 hour")
    @Max(value = 8760, message = "Maximum rental duration cannot be more than 8760 hours")
    private Integer maxRentalHours;

    private boolean deliveryAvailable;

    @DecimalMin(value = "0.00", message = "Delivery charge cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Delivery charge can have at most 8 digits and 2 decimals")
    private BigDecimal deliveryCharge;

    private CancellationPolicy cancellationPolicy;

    @Size(max = 500, message = "Cancellation instructions must be at most 500 characters")
    private String cancellationInstructions;

    public static PricingDto from(VehiclePricing pricing) {
        if (pricing == null) {
            return null;
        }
        PricingDto dto = new PricingDto();
        dto.setHourlyPrice(pricing.getHourlyPrice());
        dto.setDailyPrice(pricing.getDailyPrice());
        dto.setWeeklyPrice(pricing.getWeeklyPrice());
        dto.setMonthlyPrice(pricing.getMonthlyPrice());
        dto.setSecurityDeposit(pricing.getSecurityDeposit());
        dto.setIncludedKmPerDay(pricing.getIncludedKmPerDay());
        dto.setExtraKmCharge(pricing.getExtraKmCharge());
        dto.setLateReturnChargePerHour(pricing.getLateReturnChargePerHour());
        dto.setInsuranceChargePerDay(pricing.getInsuranceChargePerDay());
        dto.setMinRentalHours(pricing.getMinRentalHours());
        dto.setMaxRentalHours(pricing.getMaxRentalHours());
        dto.setDeliveryAvailable(pricing.isDeliveryAvailable());
        dto.setDeliveryCharge(pricing.getDeliveryCharge());
        dto.setCancellationPolicy(pricing.getCancellationPolicy());
        dto.setCancellationInstructions(pricing.getCancellationInstructions());
        return dto;
    }
}
