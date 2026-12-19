package com.rental.vehicle_service.dto.request;

import com.rental.vehicle_service.enums.MaintenanceStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MaintenanceStatusRequest {

    @NotNull(message = "Maintenance status is required")
    private MaintenanceStatus status;
}
