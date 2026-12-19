package com.rental.vehicle_service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.rental.vehicle_service.entity.VehicleRentalRules;
import com.rental.vehicle_service.enums.LicenceCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RentalRulesDto {

    private boolean helmetIncluded;

    @Min(value = 1, message = "Helmet count must be at least 1")
    @Max(value = 4, message = "Helmet count cannot be more than 4")
    private Integer helmetCount;

    private boolean roadsideAssistanceAvailable;

    @Size(max = 300, message = "Roadside assistance information must be at most 300 characters")
    private String roadsideAssistanceInfo;

    @Min(value = 16, message = "Minimum renter age must be at least 16")
    @Max(value = 75, message = "Minimum renter age cannot be more than 75")
    private Integer minimumRenterAge;

    private LicenceCategory requiredLicenceCategory;

    @Size(max = 500, message = "Geographic restrictions must be at most 500 characters")
    private String geographicRestrictions;

    @Size(max = 500, message = "Pickup and return conditions must be at most 500 characters")
    private String pickupReturnConditions;

    @Size(max = 1000, message = "Rental restrictions must be at most 1000 characters")
    private String rentalRestrictions;

    // Left null in public responses so it is omitted from JSON output
    @Size(max = 1000, message = "Owner instructions must be at most 1000 characters")
    private String ownerInstructions;

    @Size(max = 500, message = "Insurance notes must be at most 500 characters")
    private String insuranceNotes;

    public static RentalRulesDto from(VehicleRentalRules rules, boolean includeOwnerInstructions) {
        if (rules == null) {
            return null;
        }
        RentalRulesDto dto = new RentalRulesDto();
        dto.setHelmetIncluded(rules.isHelmetIncluded());
        dto.setHelmetCount(rules.getHelmetCount());
        dto.setRoadsideAssistanceAvailable(rules.isRoadsideAssistanceAvailable());
        dto.setRoadsideAssistanceInfo(rules.getRoadsideAssistanceInfo());
        dto.setMinimumRenterAge(rules.getMinimumRenterAge());
        dto.setRequiredLicenceCategory(rules.getRequiredLicenceCategory());
        dto.setGeographicRestrictions(rules.getGeographicRestrictions());
        dto.setPickupReturnConditions(rules.getPickupReturnConditions());
        dto.setRentalRestrictions(rules.getRentalRestrictions());
        dto.setInsuranceNotes(rules.getInsuranceNotes());
        if (includeOwnerInstructions) {
            dto.setOwnerInstructions(rules.getOwnerInstructions());
        }
        return dto;
    }
}
