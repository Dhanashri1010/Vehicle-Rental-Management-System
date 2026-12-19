package com.rental.vehicle_service.dto;

import com.rental.vehicle_service.entity.EvSpecification;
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
public class EvSpecificationDto {

    @DecimalMin(value = "0.1", message = "Battery capacity must be at least 0.1 kWh")
    @Digits(integer = 4, fraction = 2, message = "Battery capacity can have at most 4 digits and 2 decimals")
    private BigDecimal batteryCapacityKwh;

    // Declared by the owner. Not live battery data.
    @Min(value = 1, message = "Battery health must be at least 1 percent")
    @Max(value = 100, message = "Battery health cannot be more than 100 percent")
    private Integer batteryHealthPercent;

    @Min(value = 1, message = "Estimated range must be at least 1 km")
    @Max(value = 1000, message = "Estimated range cannot be more than 1000 km")
    private Integer estimatedRangeKm;

    @DecimalMin(value = "0.1", message = "Charging time must be at least 0.1 hours")
    @Digits(integer = 3, fraction = 1, message = "Charging time can have at most 3 digits and 1 decimal")
    private BigDecimal chargingTimeHours;

    @Size(max = 40, message = "Connector type must be at most 40 characters")
    private String chargingConnectorType;

    @Size(max = 300, message = "Charging requirements must be at most 300 characters")
    private String chargingRequirements;

    @Min(value = 1, message = "Energy consumption must be at least 1 Wh per km")
    @Max(value = 1000, message = "Energy consumption cannot be more than 1000 Wh per km")
    private Integer energyConsumptionWhPerKm;

    public static EvSpecificationDto from(EvSpecification ev) {
        if (ev == null) {
            return null;
        }
        EvSpecificationDto dto = new EvSpecificationDto();
        dto.setBatteryCapacityKwh(ev.getBatteryCapacityKwh());
        dto.setBatteryHealthPercent(ev.getBatteryHealthPercent());
        dto.setEstimatedRangeKm(ev.getEstimatedRangeKm());
        dto.setChargingTimeHours(ev.getChargingTimeHours());
        dto.setChargingConnectorType(ev.getChargingConnectorType());
        dto.setChargingRequirements(ev.getChargingRequirements());
        dto.setEnergyConsumptionWhPerKm(ev.getEnergyConsumptionWhPerKm());
        return dto;
    }
}
