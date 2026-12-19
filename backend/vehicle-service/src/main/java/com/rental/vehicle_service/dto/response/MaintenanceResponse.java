package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.VehicleMaintenance;
import com.rental.vehicle_service.enums.MaintenanceStatus;
import com.rental.vehicle_service.enums.MaintenanceType;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
public class MaintenanceResponse {

    private Long id;
    private MaintenanceType maintenanceType;
    private String description;
    private Instant startTime;
    private Instant endTime;
    private MaintenanceStatus status;
    private LocalDate nextServiceDate;
    private Instant createdAt;
    private Instant updatedAt;

    public static MaintenanceResponse from(VehicleMaintenance maintenance) {
        MaintenanceResponse response = new MaintenanceResponse();
        response.setId(maintenance.getId());
        response.setMaintenanceType(maintenance.getMaintenanceType());
        response.setDescription(maintenance.getDescription());
        response.setStartTime(maintenance.getStartTime());
        response.setEndTime(maintenance.getEndTime());
        response.setStatus(maintenance.getStatus());
        response.setNextServiceDate(maintenance.getNextServiceDate());
        response.setCreatedAt(maintenance.getCreatedAt());
        response.setUpdatedAt(maintenance.getUpdatedAt());
        return response;
    }
}
