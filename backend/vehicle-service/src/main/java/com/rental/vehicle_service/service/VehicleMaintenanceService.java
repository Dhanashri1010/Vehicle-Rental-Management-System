package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.request.MaintenanceRequest;
import com.rental.vehicle_service.dto.response.MaintenanceResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleMaintenance;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.MaintenanceStatus;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.ResourceNotFoundException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.VehicleMaintenanceRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleMaintenanceService {

    private static final List<MaintenanceStatus> ACTIVE_STATUSES =
            List.of(MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS);

    private final VehicleRepository vehicleRepository;
    private final VehicleMaintenanceRepository maintenanceRepository;
    private final IdentityVerificationService identityVerificationService;

    @Transactional
    public MaintenanceResponse addMaintenance(AuthenticatedUser user, Long vehicleId, MaintenanceRequest request) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Maintenance records cannot be added to an archived vehicle");
        }
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new InvalidVehicleDataException("Maintenance end time must be after start time");
        }

        long overlaps = maintenanceRepository.countOverlapping(
                vehicleId, ACTIVE_STATUSES, request.getStartTime(), request.getEndTime());
        if (overlaps > 0) {
            throw new InvalidVehicleStatusException("An active maintenance record already overlaps this period");
        }

        VehicleMaintenance maintenance = new VehicleMaintenance();
        maintenance.setVehicle(vehicle);
        maintenance.setMaintenanceType(request.getMaintenanceType());
        maintenance.setDescription(trimToNull(request.getDescription()));
        maintenance.setStartTime(request.getStartTime());
        maintenance.setEndTime(request.getEndTime());
        maintenance.setStatus(MaintenanceStatus.SCHEDULED);
        maintenance.setNextServiceDate(request.getNextServiceDate());

        return MaintenanceResponse.from(maintenanceRepository.save(maintenance));
    }

    @Transactional(readOnly = true)
    public List<MaintenanceResponse> listMaintenance(AuthenticatedUser user, Long vehicleId) {
        findOwnedVehicle(user, vehicleId);
        return maintenanceRepository.findByVehicleIdOrderByStartTimeDesc(vehicleId).stream()
                .map(MaintenanceResponse::from)
                .toList();
    }

    @Transactional
    public MaintenanceResponse updateStatus(AuthenticatedUser user,
                                            Long vehicleId,
                                            Long maintenanceId,
                                            MaintenanceStatus newStatus) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Maintenance records of an archived vehicle cannot be changed");
        }

        VehicleMaintenance maintenance = maintenanceRepository.findByIdAndVehicleId(maintenanceId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Maintenance record not found with id " + maintenanceId));

        MaintenanceStatus current = maintenance.getStatus();
        if (current == MaintenanceStatus.COMPLETED || current == MaintenanceStatus.CANCELLED) {
            throw new InvalidVehicleStatusException(
                    "A " + current + " maintenance record cannot be updated");
        }
        if (current == MaintenanceStatus.IN_PROGRESS && newStatus == MaintenanceStatus.SCHEDULED) {
            throw new InvalidVehicleStatusException("Cannot move maintenance back from IN_PROGRESS to SCHEDULED");
        }

        maintenance.setStatus(newStatus);
        return MaintenanceResponse.from(maintenanceRepository.save(maintenance));
    }

    @Transactional
    public MaintenanceResponse completeMaintenance(AuthenticatedUser user, Long vehicleId, Long maintenanceId) {
        return updateStatus(user, vehicleId, maintenanceId, MaintenanceStatus.COMPLETED);
    }

    private Vehicle findOwnedVehicle(AuthenticatedUser user, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }
        return vehicle;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
