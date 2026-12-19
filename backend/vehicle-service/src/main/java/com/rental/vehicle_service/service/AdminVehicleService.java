package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.request.AdminDecisionRequest;
import com.rental.vehicle_service.dto.response.VehicleOwnerResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleDocument;
import com.rental.vehicle_service.enums.ActorRole;
import com.rental.vehicle_service.enums.DocumentStatus;
import com.rental.vehicle_service.enums.DocumentType;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.HistoryEventType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.VehicleDocumentRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminVehicleService {

    private final VehicleRepository vehicleRepository;
    private final VehicleDocumentRepository vehicleDocumentRepository;
    private final IdentityVerificationService identityVerificationService;
    private final VehicleService vehicleService;
    private final VehicleQueryService vehicleQueryService;

    @Transactional
    public VehicleOwnerResponse approveVehicle(AuthenticatedUser admin, Long vehicleId, AdminDecisionRequest request) {
        identityVerificationService.requireRole(admin, "ADMIN");
        Vehicle vehicle = findVehicle(vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("An archived vehicle cannot be approved");
        }
        if (vehicle.getVerificationStatus() != VerificationStatus.PENDING) {
            throw new InvalidVehicleStatusException("Only vehicles with PENDING verification can be approved");
        }

        ensureRequiredDocumentsVerified(vehicle);

        String remarks = request == null ? null : trimToNull(request.getRemarks());
        vehicle.setVerificationStatus(VerificationStatus.APPROVED);
        vehicle.setRejectionReason(null);
        vehicle.setAdminRemarks(remarks);
        vehicle.setVerifiedByAdminId(admin.getUserId());
        vehicle.setVerifiedAt(Instant.now());
        vehicleRepository.save(vehicle);

        vehicleService.recordHistory(vehicle, HistoryEventType.APPROVED, admin.getUserId(), ActorRole.ADMIN,
                VerificationStatus.PENDING, VerificationStatus.APPROVED,
                vehicle.getListingStatus(), vehicle.getListingStatus(),
                remarks != null ? remarks : "Vehicle approved by admin");

        return vehicleQueryService.buildOwnerResponse(vehicle);
    }

    @Transactional
    public VehicleOwnerResponse rejectVehicle(AuthenticatedUser admin, Long vehicleId, AdminDecisionRequest request) {
        identityVerificationService.requireRole(admin, "ADMIN");
        Vehicle vehicle = findVehicle(vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("An archived vehicle cannot be rejected");
        }
        if (vehicle.getVerificationStatus() != VerificationStatus.PENDING) {
            throw new InvalidVehicleStatusException("Only vehicles with PENDING verification can be rejected");
        }

        String reason = requireReason(request, "Rejection reason is required");
        String remarks = trimToNull(request.getRemarks());

        vehicle.setVerificationStatus(VerificationStatus.REJECTED);
        vehicle.setRejectionReason(reason);
        vehicle.setAdminRemarks(remarks);
        vehicle.setVerifiedByAdminId(admin.getUserId());
        vehicle.setVerifiedAt(Instant.now());
        vehicleRepository.save(vehicle);

        vehicleService.recordHistory(vehicle, HistoryEventType.REJECTED, admin.getUserId(), ActorRole.ADMIN,
                VerificationStatus.PENDING, VerificationStatus.REJECTED,
                vehicle.getListingStatus(), vehicle.getListingStatus(),
                reason);

        return vehicleQueryService.buildOwnerResponse(vehicle);
    }

    @Transactional
    public VehicleOwnerResponse requestCorrections(AuthenticatedUser admin,
            Long vehicleId,
            AdminDecisionRequest request) {
        identityVerificationService.requireRole(admin, "ADMIN");
        Vehicle vehicle = findVehicle(vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("An archived vehicle cannot be updated");
        }
        if (vehicle.getVerificationStatus() != VerificationStatus.PENDING) {
            throw new InvalidVehicleStatusException(
                    "Corrections can only be requested for vehicles with PENDING verification");
        }

        String reason = requireReason(request, "Correction instructions are required");
        String remarks = trimToNull(request.getRemarks());

        vehicle.setVerificationStatus(VerificationStatus.CORRECTION_REQUESTED);
        vehicle.setRejectionReason(reason);
        vehicle.setAdminRemarks(remarks);
        vehicle.setVerifiedByAdminId(admin.getUserId());
        vehicle.setVerifiedAt(Instant.now());
        vehicleRepository.save(vehicle);

        vehicleService.recordHistory(vehicle, HistoryEventType.CORRECTION_REQUESTED,
                admin.getUserId(), ActorRole.ADMIN,
                VerificationStatus.PENDING, VerificationStatus.CORRECTION_REQUESTED,
                vehicle.getListingStatus(), vehicle.getListingStatus(),
                reason);

        return vehicleQueryService.buildOwnerResponse(vehicle);
    }

    @Transactional
    public VehicleOwnerResponse suspendVehicle(AuthenticatedUser admin, Long vehicleId, AdminDecisionRequest request) {
        identityVerificationService.requireRole(admin, "ADMIN");
        Vehicle vehicle = findVehicle(vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("An archived vehicle cannot be suspended");
        }
        if (vehicle.getListingStatus() == ListingStatus.SUSPENDED) {
            throw new InvalidVehicleStatusException("Vehicle is already suspended");
        }

        String reason = requireReason(request, "Suspension reason is required");
        ListingStatus oldListing = vehicle.getListingStatus();

        vehicle.setListingStatus(ListingStatus.SUSPENDED);
        vehicle.setAdminRemarks(reason);
        vehicleRepository.save(vehicle);

        vehicleService.recordHistory(vehicle, HistoryEventType.SUSPENDED, admin.getUserId(), ActorRole.ADMIN,
                vehicle.getVerificationStatus(), vehicle.getVerificationStatus(),
                oldListing, ListingStatus.SUSPENDED,
                reason);

        return vehicleQueryService.buildOwnerResponse(vehicle);
    }

    @Transactional
    public VehicleOwnerResponse reactivateVehicle(AuthenticatedUser admin,
            Long vehicleId,
            AdminDecisionRequest request) {
        identityVerificationService.requireRole(admin, "ADMIN");
        Vehicle vehicle = findVehicle(vehicleId);

        if (vehicle.getListingStatus() != ListingStatus.SUSPENDED) {
            throw new InvalidVehicleStatusException("Only a suspended vehicle can be reactivated");
        }

        ListingStatus targetListing = vehicle.getVerificationStatus() == VerificationStatus.APPROVED
                ? ListingStatus.ACTIVE
                : ListingStatus.DRAFT;
        String remarks = request == null ? null : trimToNull(request.getRemarks());

        vehicle.setListingStatus(targetListing);
        vehicle.setAdminRemarks(remarks);
        vehicleRepository.save(vehicle);

        vehicleService.recordHistory(vehicle, HistoryEventType.REACTIVATED, admin.getUserId(), ActorRole.ADMIN,
                vehicle.getVerificationStatus(), vehicle.getVerificationStatus(),
                ListingStatus.SUSPENDED, targetListing,
                remarks != null ? remarks : "Vehicle reactivated by admin");

        return vehicleQueryService.buildOwnerResponse(vehicle);
    }

    private Vehicle findVehicle(Long vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
    }

    private void ensureRequiredDocumentsVerified(Vehicle vehicle) {
        List<VehicleDocument> documents = vehicleDocumentRepository.findByVehicleId(vehicle.getId());
        requireVerifiedDocument(documents, DocumentType.REGISTRATION_CERTIFICATE, "Registration certificate");
        requireVerifiedDocument(documents, DocumentType.INSURANCE, "Insurance document");
        if (vehicle.getFuelType() != FuelType.ELECTRIC) {
            requireVerifiedDocument(documents, DocumentType.POLLUTION_CERTIFICATE, "Pollution certificate");
        }
    }

    private void requireVerifiedDocument(List<VehicleDocument> documents, DocumentType type, String label) {
        LocalDate today = LocalDate.now();
        for (VehicleDocument doc : documents) {
            if (doc.getDocumentType() == type && doc.getStatus() == DocumentStatus.VERIFIED) {
                if (doc.getExpiryDate() == null || !doc.getExpiryDate().isBefore(today)) {
                    return;
                }
            }
        }
        throw new InvalidVehicleStatusException(label + " must be verified and not expired before approval");
    }

    private String requireReason(AdminDecisionRequest request, String message) {
        if (request == null || request.getReason() == null || request.getReason().isBlank()) {
            throw new InvalidVehicleDataException(message);
        }
        return request.getReason().trim();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
