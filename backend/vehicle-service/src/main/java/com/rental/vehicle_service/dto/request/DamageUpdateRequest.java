package com.rental.vehicle_service.dto.request;

import com.rental.vehicle_service.enums.DamageStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DamageUpdateRequest {

    @NotNull(message = "Damage status is required")
    private DamageStatus status;

    @Size(max = 500, message = "Repair notes must be at most 500 characters")
    private String repairNotes;
}
