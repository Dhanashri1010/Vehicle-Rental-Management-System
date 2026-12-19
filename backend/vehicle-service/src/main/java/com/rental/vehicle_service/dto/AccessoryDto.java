package com.rental.vehicle_service.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.rental.vehicle_service.entity.VehicleAccessory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class AccessoryDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotBlank(message = "Accessory name is required")
    @Size(max = 100, message = "Accessory name must be at most 100 characters")
    private String name;

    // True when the accessory comes with the rental at no extra cost
    private boolean includedFree = true;

    @DecimalMin(value = "0.00", message = "Extra charge cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Extra charge can have at most 8 digits and 2 decimals")
    private BigDecimal extraCharge;

    public static AccessoryDto from(VehicleAccessory accessory) {
        AccessoryDto dto = new AccessoryDto();
        dto.setId(accessory.getId());
        dto.setName(accessory.getName());
        dto.setIncludedFree(accessory.isIncludedFree());
        dto.setExtraCharge(accessory.getExtraCharge());
        return dto;
    }
}
