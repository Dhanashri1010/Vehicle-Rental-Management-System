package com.rental.vehicle_service.dto.request;

import com.rental.vehicle_service.enums.MaintenanceType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
public class MaintenanceRequest {

    @NotNull(message = "Maintenance type is required")
    private MaintenanceType maintenanceType;

    @Size(max = 500, message = "Description must be at most 500 characters")
    private String description;

    @NotNull(message = "Start time is required")
    private Instant startTime;

    @NotNull(message = "End time is required")
    private Instant endTime;

    private LocalDate nextServiceDate;
}
