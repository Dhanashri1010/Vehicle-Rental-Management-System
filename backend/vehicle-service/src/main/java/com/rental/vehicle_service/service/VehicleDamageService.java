package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.request.DamageRecordRequest;
import com.rental.vehicle_service.dto.request.DamageUpdateRequest;
import com.rental.vehicle_service.dto.response.DamageRecordResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleDamageRecord;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.enums.DamageStatus;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.ResourceNotFoundException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.VehicleDamageRecordRepository;
import com.rental.vehicle_service.repository.VehiclePhotoRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VehicleDamageService {

    private final VehicleRepository vehicleRepository;
    private final VehicleDamageRecordRepository damageRecordRepository;
    private final VehiclePhotoRepository vehiclePhotoRepository;
    private final IdentityVerificationService identityVerificationService;

    @Transactional
    public DamageRecordResponse createDamageRecord(AuthenticatedUser user,
                                                   Long vehicleId,
                                                   DamageRecordRequest request) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Damage records cannot be added to an archived vehicle");
        }

        VehicleDamageRecord record = new VehicleDamageRecord();
        record.setVehicle(vehicle);
        record.setDescription(request.getDescription().trim());
        record.setSeverity(request.getSeverity());
        record.setStatus(DamageStatus.OPEN);
        record.setRecordedByUserId(user.getUserId());
        record.setRepairNotes(trimToNull(request.getRepairNotes()));

        VehicleDamageRecord saved = damageRecordRepository.save(record);
        return DamageRecordResponse.from(saved, List.of());
    }

    @Transactional(readOnly = true)
    public List<DamageRecordResponse> listDamageRecords(AuthenticatedUser user, Long vehicleId) {
        findOwnedVehicle(user, vehicleId);
        List<VehicleDamageRecord> records = damageRecordRepository.findByVehicleIdOrderByCreatedAtDesc(vehicleId);
        List<DamageRecordResponse> responses = new ArrayList<>();
        for (VehicleDamageRecord record : records) {
            List<VehiclePhoto> photos = vehiclePhotoRepository
                    .findByVehicleIdAndDamageRecordIdOrderBySortOrderAsc(vehicleId, record.getId());
            responses.add(DamageRecordResponse.from(record, photos));
        }
        return responses;
    }

    @Transactional
    public DamageRecordResponse updateDamageStatus(AuthenticatedUser user,
                                                   Long vehicleId,
                                                   Long damageId,
                                                   DamageUpdateRequest request) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Damage records of an archived vehicle cannot be changed");
        }

        VehicleDamageRecord record = damageRecordRepository.findByIdAndVehicleId(damageId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Damage record not found with id " + damageId));

        record.setStatus(request.getStatus());
        if (request.getRepairNotes() != null) {
            record.setRepairNotes(trimToNull(request.getRepairNotes()));
        }
        record.setRepairedAt(request.getStatus() == DamageStatus.REPAIRED ? Instant.now() : null);

        VehicleDamageRecord saved = damageRecordRepository.save(record);
        List<VehiclePhoto> photos = vehiclePhotoRepository
                .findByVehicleIdAndDamageRecordIdOrderBySortOrderAsc(vehicleId, saved.getId());
        return DamageRecordResponse.from(saved, photos);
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
