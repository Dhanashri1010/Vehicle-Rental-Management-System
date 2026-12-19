package com.rental.vehicle_service.dto;

import com.rental.vehicle_service.entity.VehicleProgram;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProgramDto {

    private boolean deliveryRiderEligible;

    private boolean commercialUseAllowed;

    @Size(max = 500, message = "Usage restrictions must be at most 500 characters")
    private String usageRestrictions;

    private boolean upgradeEligible;

    public static ProgramDto from(VehicleProgram program) {
        if (program == null) {
            return null;
        }
        ProgramDto dto = new ProgramDto();
        dto.setDeliveryRiderEligible(program.isDeliveryRiderEligible());
        dto.setCommercialUseAllowed(program.isCommercialUseAllowed());
        dto.setUsageRestrictions(program.getUsageRestrictions());
        dto.setUpgradeEligible(program.isUpgradeEligible());
        return dto;
    }
}
