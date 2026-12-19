package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.request.AvailabilityBlockRequest;
import com.rental.vehicle_service.dto.response.AvailabilityBlockResponse;
import com.rental.vehicle_service.dto.response.AvailabilityCheckResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleAvailabilityBlock;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.MaintenanceStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.ResourceNotFoundException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.VehicleAvailabilityBlockRepository;
import com.rental.vehicle_service.repository.VehicleMaintenanceRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleAvailabilityService {

    private static final List<MaintenanceStatus> BLOCKING_MAINTENANCE_STATUSES = List.of(MaintenanceStatus.SCHEDULED,
            MaintenanceStatus.IN_PROGRESS);

    private final VehicleRepository vehicleRepository;
    private final VehicleAvailabilityBlockRepository availabilityBlockRepository;
    private final VehicleMaintenanceRepository maintenanceRepository;
    private final IdentityVerificationService identityVerificationService;

    @Transactional
    public AvailabilityBlockResponse addBlock(AuthenticatedUser user, Long vehicleId,
            AvailabilityBlockRequest request) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Availability blocks cannot be added to an archived vehicle");
        }

        validateRange(request.getStartTime(), request.getEndTime());
        if (request.getEndTime().isBefore(Instant.now())) {
            throw new InvalidVehicleDataException("Availability block cannot end in the past");
        }

        long overlaps = availabilityBlockRepository.countOverlapping(
                vehicleId, request.getStartTime(), request.getEndTime());
        if (overlaps > 0) {
            throw new InvalidVehicleStatusException("This period overlaps an existing availability block");
        }

        VehicleAvailabilityBlock block = new VehicleAvailabilityBlock();
        block.setVehicle(vehicle);
        block.setStartTime(request.getStartTime());
        block.setEndTime(request.getEndTime());
        block.setReason(request.getReason());
        block.setNote(trimToNull(request.getNote()));

        return AvailabilityBlockResponse.from(availabilityBlockRepository.save(block));
    }

    @Transactional(readOnly = true)
    public List<AvailabilityBlockResponse> listBlocks(AuthenticatedUser user, Long vehicleId) {
        findOwnedVehicle(user, vehicleId);
        return availabilityBlockRepository.findByVehicleIdOrderByStartTimeAsc(vehicleId).stream()
                .map(AvailabilityBlockResponse::from)
                .toList();
    }

    @Transactional
    public void removeBlock(AuthenticatedUser user, Long vehicleId, Long blockId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Availability blocks cannot be removed from an archived vehicle");
        }

        VehicleAvailabilityBlock block = availabilityBlockRepository.findByIdAndVehicleId(blockId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Availability block not found with id " + blockId));

        availabilityBlockRepository.delete(block);
    }

    @Transactional(readOnly = true)
    public AvailabilityCheckResponse checkAvailability(Long vehicleId, Instant startTime, Instant endTime) {
        validateRange(startTime, endTime);

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));

        if (vehicle.getVerificationStatus() != VerificationStatus.APPROVED
                || vehicle.getListingStatus() != ListingStatus.ACTIVE) {
            return new AvailabilityCheckResponse(
                    vehicleId, startTime, endTime, false, "Vehicle is not active for rental");
        }

        if (availabilityBlockRepository.countOverlapping(vehicleId, startTime, endTime) > 0) {
            return new AvailabilityCheckResponse(
                    vehicleId, startTime, endTime, false, "Vehicle is blocked by the owner for this period");
        }

        if (maintenanceRepository.countOverlapping(vehicleId, BLOCKING_MAINTENANCE_STATUSES, startTime, endTime) > 0) {
            return new AvailabilityCheckResponse(
                    vehicleId, startTime, endTime, false, "Vehicle is scheduled for maintenance during this period");
        }

        return new AvailabilityCheckResponse(vehicleId, startTime, endTime, true, "Vehicle is available");
    }

    private Vehicle findOwnedVehicle(AuthenticatedUser user, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }
        return vehicle;
    }

    private void validateRange(Instant startTime, Instant endTime) {
        if (startTime == null || endTime == null) {
            throw new InvalidVehicleDataException("Start time and end time are required");
        }
        if (!endTime.isAfter(startTime)) {
            throw new InvalidVehicleDataException("End time must be after start time");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
