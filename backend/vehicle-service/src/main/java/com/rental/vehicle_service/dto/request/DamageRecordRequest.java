package com.rental.vehicle_service.dto.request;

import com.rental.vehicle_service.enums.DamageSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DamageRecordRequest {

    @NotBlank(message = "Damage description is required")
    @Size(max = 1000, message = "Description must be at most 1000 characters")
    private String description;

    @NotNull(message = "Damage severity is required")
    private DamageSeverity severity;

    @Size(max = 500, message = "Repair notes must be at most 500 characters")
    private String repairNotes;
}
