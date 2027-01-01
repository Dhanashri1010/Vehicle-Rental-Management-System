package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.AccessoryDto;
import com.rental.vehicle_service.dto.EvSpecificationDto;
import com.rental.vehicle_service.dto.ProgramDto;
import com.rental.vehicle_service.dto.RentalRulesDto;
import com.rental.vehicle_service.dto.request.CreateVehicleRequest;
import com.rental.vehicle_service.dto.request.VehicleRequest;
import com.rental.vehicle_service.dto.response.VehicleOwnerResponse;
import com.rental.vehicle_service.entity.EvSpecification;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleAccessory;
import com.rental.vehicle_service.entity.VehicleDocument;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.entity.VehicleProgram;
import com.rental.vehicle_service.entity.VehicleRentalRules;
import com.rental.vehicle_service.entity.VehicleStatusHistory;
import com.rental.vehicle_service.enums.ActorRole;
import com.rental.vehicle_service.enums.DocumentStatus;
import com.rental.vehicle_service.enums.DocumentType;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.HistoryEventType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.PhotoType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.DuplicateVehicleException;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.EvSpecificationRepository;
import com.rental.vehicle_service.repository.VehicleAccessoryRepository;
import com.rental.vehicle_service.repository.VehicleDocumentRepository;
import com.rental.vehicle_service.repository.VehiclePhotoRepository;
import com.rental.vehicle_service.repository.VehiclePricingRepository;
import com.rental.vehicle_service.repository.VehicleProgramRepository;
import com.rental.vehicle_service.repository.VehicleRentalRulesRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.repository.VehicleStatusHistoryRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final VehiclePricingRepository vehiclePricingRepository;
    private final VehicleProgramRepository vehicleProgramRepository;
    private final VehicleRentalRulesRepository vehicleRentalRulesRepository;
    private final EvSpecificationRepository evSpecificationRepository;
    private final VehicleAccessoryRepository vehicleAccessoryRepository;
    private final VehiclePhotoRepository vehiclePhotoRepository;
    private final VehicleDocumentRepository vehicleDocumentRepository;
    private final VehicleStatusHistoryRepository vehicleStatusHistoryRepository;
    private final IdentityVerificationService identityVerificationService;
    private final VehiclePricingService vehiclePricingService;

    // ================================================================ create

    @Transactional
    public VehicleOwnerResponse createVehicle(AuthenticatedUser user, CreateVehicleRequest request) {
        // Confirm with Identity Service that the account is active and still holds OWNER
        identityVerificationService.requireRole(user, "OWNER");

        validateDetails(request);
        if (request.getPricing() != null) {
            vehiclePricingService.validatePricing(request.getPricing());
        }

        String registrationNumber = normalizeRegistrationNumber(request.getRegistrationNumber());
        if (vehicleRepository.existsByRegistrationNumber(registrationNumber)) {
            throw new DuplicateVehicleException("A vehicle with this registration number is already registered");
        }

        Vehicle vehicle = new Vehicle();
        // The owner always comes from the verified token, never from the request
        vehicle.setOwnerId(user.getUserId());
        applyDetails(vehicle, request, registrationNumber); // apply's vehicle basic information
        applyCollections(vehicle, request); // apply's vehicle purposes and features
        vehicle = vehicleRepository.save(vehicle); // save's the vehicle

        applySections(vehicle, request);
        if (request.getPricing() != null) {
            vehiclePricingService.validateAndSavePricing(vehicle, request.getPricing());
        }

        recordHistory(vehicle, HistoryEventType.CREATED, user,
                null, VerificationStatus.NOT_SUBMITTED, null, ListingStatus.DRAFT, "Listing created");

        return buildOwnerResponse(vehicle);
    }

    // ================================================================ update

    @Transactional
    public VehicleOwnerResponse updateVehicle(AuthenticatedUser user, Long vehicleId, VehicleRequest request) {
        identityVerificationService.requireRole(user, "OWNER");

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));

        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }
        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("An archived vehicle cannot be changed");
        }
        if (vehicle.getVerificationStatus() == VerificationStatus.PENDING) {
            throw new InvalidVehicleStatusException(
                    "A vehicle that is under review cannot be edited until the review is finished");
        }

        validateDetails(request);

        String registrationNumber = normalizeRegistrationNumber(request.getRegistrationNumber());
        if (vehicleRepository.existsByRegistrationNumberAndIdNot(registrationNumber, vehicleId)) {
            throw new DuplicateVehicleException("A vehicle with this registration number is already registered");
        }

        // Check critical fields before overwriting them on the entity
        boolean criticalChange = isCriticalChange(vehicle, request, registrationNumber);
        VerificationStatus oldVerification = vehicle.getVerificationStatus();
        ListingStatus oldListing = vehicle.getListingStatus();

        applyDetails(vehicle, request, registrationNumber);
        applyCollections(vehicle, request);
        applySections(vehicle, request);

        // Changing key details of an approved vehicle requires a fresh admin review
        if (criticalChange && oldVerification == VerificationStatus.APPROVED) {
            vehicle.setVerificationStatus(VerificationStatus.PENDING);
            vehicle.setRejectionReason(null);
            vehicle.setAdminRemarks(null);
            vehicle.setVerifiedByAdminId(null);
            vehicle.setVerifiedAt(null);
            if (oldListing == ListingStatus.ACTIVE) {
                vehicle.setListingStatus(ListingStatus.INACTIVE);
            }
            recordHistory(vehicle, HistoryEventType.RESUBMITTED, user,
                    oldVerification, vehicle.getVerificationStatus(), oldListing, vehicle.getListingStatus(),
                    "Key vehicle details were changed after approval. Review needed again.");
        }

        vehicleRepository.save(vehicle);
        return buildOwnerResponse(vehicle);
    }

    // ================================================================ owner lifecycle

    @Transactional
    public VehicleOwnerResponse submitForVerification(AuthenticatedUser user, Long vehicleId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED
                || vehicle.getListingStatus() == ListingStatus.SUSPENDED) {
            throw new InvalidVehicleStatusException(
                    "A suspended or archived vehicle cannot be submitted for verification");
        }
        VerificationStatus oldVerification = vehicle.getVerificationStatus();
        if (oldVerification == VerificationStatus.PENDING || oldVerification == VerificationStatus.APPROVED) {
            throw new InvalidVehicleStatusException(
                    "Only vehicles in NOT_SUBMITTED, REJECTED or CORRECTION_REQUESTED state can be submitted");
        }


        // Ensures pricing, at least one public photo, and valid RC, Insurance,
        // and (for non-EV) PUC documents exist before admin submission.
        validateReadyForSubmission(vehicle);

        HistoryEventType eventType = oldVerification == VerificationStatus.NOT_SUBMITTED
                ? HistoryEventType.SUBMITTED
                : HistoryEventType.RESUBMITTED;

        vehicle.setVerificationStatus(VerificationStatus.PENDING);
        vehicle.setRejectionReason(null);
        vehicle.setAdminRemarks(null);
        vehicle.setVerifiedByAdminId(null);
        vehicle.setVerifiedAt(null);
        vehicleRepository.save(vehicle);

        recordHistory(vehicle, eventType, user.getUserId(), ActorRole.OWNER,
                oldVerification, VerificationStatus.PENDING,
                vehicle.getListingStatus(), vehicle.getListingStatus(),
                "Submitted for admin verification");

        return buildOwnerResponse(vehicle);
    }

    @Transactional
    public VehicleOwnerResponse activateVehicle(AuthenticatedUser user, Long vehicleId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED
                || vehicle.getListingStatus() == ListingStatus.SUSPENDED) {
            throw new InvalidVehicleStatusException("A suspended or archived vehicle cannot be activated by the owner");
        }
        if (vehicle.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw new InvalidVehicleStatusException("Only approved vehicles can be activated");
        }
        if (vehicle.getListingStatus() == ListingStatus.ACTIVE) {
            throw new InvalidVehicleStatusException("Vehicle is already active");
        }

        ListingStatus oldListing = vehicle.getListingStatus();
        vehicle.setListingStatus(ListingStatus.ACTIVE);
        vehicleRepository.save(vehicle);

        recordHistory(vehicle, HistoryEventType.ACTIVATED, user.getUserId(), ActorRole.OWNER,
                vehicle.getVerificationStatus(), vehicle.getVerificationStatus(),
                oldListing, ListingStatus.ACTIVE,
                "Listing activated by owner");

        return buildOwnerResponse(vehicle);
    }

    @Transactional
    public VehicleOwnerResponse deactivateVehicle(AuthenticatedUser user, Long vehicleId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() != ListingStatus.ACTIVE) {
            throw new InvalidVehicleStatusException("Only an active vehicle can be deactivated");
        }

        vehicle.setListingStatus(ListingStatus.INACTIVE);
        vehicleRepository.save(vehicle);

        recordHistory(vehicle, HistoryEventType.DEACTIVATED, user.getUserId(), ActorRole.OWNER,
                vehicle.getVerificationStatus(), vehicle.getVerificationStatus(),
                ListingStatus.ACTIVE, ListingStatus.INACTIVE,
                "Listing deactivated by owner");

        return buildOwnerResponse(vehicle);
    }

    @Transactional
    public VehicleOwnerResponse archiveVehicle(AuthenticatedUser user, Long vehicleId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Vehicle is already archived");
        }

        ListingStatus oldListing = vehicle.getListingStatus();
        vehicle.setListingStatus(ListingStatus.ARCHIVED);
        vehicleRepository.save(vehicle);

        recordHistory(vehicle, HistoryEventType.ARCHIVED, user.getUserId(), ActorRole.OWNER,
                vehicle.getVerificationStatus(), vehicle.getVerificationStatus(),
                oldListing, ListingStatus.ARCHIVED,
                "Listing archived by owner");

        return buildOwnerResponse(vehicle);
    }

    private Vehicle findOwnedVehicle(AuthenticatedUser user, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }
        return vehicle;
    }

    private void validateReadyForSubmission(Vehicle vehicle) {
        Long vehicleId = vehicle.getId();
        if (vehiclePricingRepository.findByVehicleId(vehicleId).isEmpty()) {
            throw new InvalidVehicleStatusException("Pricing must be configured before submitting for verification");
        }

        List<VehiclePhoto> photos = vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(vehicleId);
        boolean hasPublicPhoto = false;
        for (VehiclePhoto photo : photos) {
            if (photo.getPhotoType() != PhotoType.DAMAGE) {
                hasPublicPhoto = true;
                break;
            }
        }
        if (!hasPublicPhoto) {
            throw new InvalidVehicleStatusException("At least one vehicle photo is required before submitting");
        }

        List<VehicleDocument> documents = vehicleDocumentRepository.findByVehicleId(vehicleId);
        requireUsableDocument(documents, DocumentType.REGISTRATION_CERTIFICATE, "Registration certificate");
        requireUsableDocument(documents, DocumentType.INSURANCE, "Insurance document");
        if (vehicle.getFuelType() != FuelType.ELECTRIC) {
            requireUsableDocument(documents, DocumentType.POLLUTION_CERTIFICATE, "Pollution certificate");
        }
    }

    private void requireUsableDocument(List<VehicleDocument> documents, DocumentType type, String label) {
        LocalDate today = LocalDate.now();
        for (VehicleDocument doc : documents) {
            if (doc.getDocumentType() == type && doc.getStatus() != DocumentStatus.REJECTED) {
                if (doc.getExpiryDate() == null || !doc.getExpiryDate().isBefore(today)) {
                    return;
                }
            }
        }
        throw new InvalidVehicleStatusException(
                label + " (valid and not rejected/expired) is required before submitting");
    }

    // ================================================================ validation

    private void validateDetails(VehicleRequest request) {
        if (request.getManufacturingYear() > Year.now().getValue()) {
            throw new InvalidVehicleDataException("Manufacturing year cannot be in the future");
        }

        if ((request.getLatitude() == null) != (request.getLongitude() == null)) {
            throw new InvalidVehicleDataException("Latitude and longitude must be given together");
        }

        VehicleCategory category = request.getCategory();
        boolean electricFuel = request.getFuelType() == FuelType.ELECTRIC;

        if (category.isElectric() && !electricFuel) {
            throw new InvalidVehicleDataException("An electric vehicle category needs the ELECTRIC fuel type");
        }
        if (!category.isElectric() && category != VehicleCategory.OTHER && electricFuel) {
            throw new InvalidVehicleDataException("The ELECTRIC fuel type needs an electric vehicle category");
        }
        if (electricFuel && (request.getEngineCapacityCc() != null || request.getMileageKmpl() != null)) {
            throw new InvalidVehicleDataException(
                    "Engine capacity and mileage do not apply to electric vehicles. Use the EV specification.");
        }
        if (!electricFuel && request.getEvSpecification() != null) {
            throw new InvalidVehicleDataException("An EV specification is only allowed for electric vehicles");
        }

        if (request.getDeclaredCo2GramsPerKm() != null && isBlank(request.getEmissionDataSource())) {
            throw new InvalidVehicleDataException("The emission data source is required when a CO2 figure is given");
        }
        if (request.getDeclaredCo2GramsPerKm() == null && !isBlank(request.getEmissionDataSource())) {
            throw new InvalidVehicleDataException("An emission data source needs a CO2 figure");
        }

        RentalRulesDto rules = request.getRentalRules();
        if (rules != null) {
            if (!rules.isHelmetIncluded() && rules.getHelmetCount() != null) {
                throw new InvalidVehicleDataException("Helmet count is only allowed when a helmet is included");
            }
            if (!rules.isRoadsideAssistanceAvailable() && !isBlank(rules.getRoadsideAssistanceInfo())) {
                throw new InvalidVehicleDataException(
                        "Roadside assistance information needs roadside assistance to be marked available");
            }
        }

        if (request.getAccessories() != null) {
            Set<String> names = new HashSet<>();
            for (AccessoryDto accessory : request.getAccessories()) {
                String cleanName = accessory.getName().trim();
                if (!names.add(cleanName.toLowerCase(Locale.ROOT))) {
                    throw new InvalidVehicleDataException("Accessory '" + cleanName + "' is listed more than once");
                }
                if (!accessory.isIncludedFree()
                        && (accessory.getExtraCharge() == null
                        || accessory.getExtraCharge().compareTo(BigDecimal.ZERO) <= 0)) {
                    throw new InvalidVehicleDataException(
                            "A paid accessory needs an extra charge greater than zero: " + cleanName);
                }
            }
        }
    }

    // ================================================================ saving request data to entities

    private void applyDetails(Vehicle vehicle, VehicleRequest request, String registrationNumber) {
        vehicle.setName(request.getName().trim());
        vehicle.setCategory(request.getCategory());
        vehicle.setBrand(request.getBrand().trim());
        vehicle.setModel(request.getModel().trim());
        vehicle.setVariant(trimToNull(request.getVariant()));
        vehicle.setManufacturingYear(request.getManufacturingYear());
        vehicle.setRegistrationNumber(registrationNumber);
        vehicle.setFuelType(request.getFuelType());
        vehicle.setTransmission(request.getTransmission());
        vehicle.setEngineCapacityCc(request.getEngineCapacityCc());
        vehicle.setSeatingCapacity(request.getSeatingCapacity());
        vehicle.setColour(request.getColour().trim());
        vehicle.setMileageKmpl(request.getMileageKmpl());
        vehicle.setDescription(trimToNull(request.getDescription()));

        vehicle.setCity(request.getCity().trim());
        vehicle.setArea(request.getArea().trim());
        vehicle.setLatitude(request.getLatitude());
        vehicle.setLongitude(request.getLongitude());
        vehicle.setPickupAddress(request.getPickupAddress().trim());

        vehicle.setDeclaredCo2GramsPerKm(request.getDeclaredCo2GramsPerKm());
        vehicle.setEmissionDataSource(trimToNull(request.getEmissionDataSource()));
    }

    // A list that is not in the request is left alone. A list that is sent replaces the old one.
    private void applyCollections(Vehicle vehicle, VehicleRequest request) {
        if (request.getPurposes() != null) {
            vehicle.getPurposes().clear();
            vehicle.getPurposes().addAll(request.getPurposes());
        }
        if (request.getFeatures() != null) {
            vehicle.getFeatures().clear();
            vehicle.getFeatures().addAll(cleanFeatures(request.getFeatures()));
        }
    }

    // These require the vehicle to already have a generated id
    private void applySections(Vehicle vehicle, VehicleRequest request) {
        if (request.getProgram() != null) {
            saveProgram(vehicle, request.getProgram());
        }
        if (request.getRentalRules() != null) {
            saveRentalRules(vehicle, request.getRentalRules());
        }
        if (request.getEvSpecification() != null) {
            saveEvSpecification(vehicle, request.getEvSpecification());
        } else if (request.getFuelType() != FuelType.ELECTRIC) {
            // The vehicle is not electric, so remove any old EV specification
            EvSpecification existingEv = evSpecificationRepository.findByVehicleId(vehicle.getId()).orElse(null);
            if (existingEv != null) {
                evSpecificationRepository.delete(existingEv);
            }
        }
        if (request.getAccessories() != null) {
            replaceAccessories(vehicle, request.getAccessories());
        }
    }

    private void saveProgram(Vehicle vehicle, ProgramDto request) {
        VehicleProgram program = vehicleProgramRepository.findByVehicleId(vehicle.getId()).orElse(null);
        if (program == null) {
            program = new VehicleProgram();
            program.setVehicle(vehicle);
        }

        program.setDeliveryRiderEligible(request.isDeliveryRiderEligible());
        program.setCommercialUseAllowed(request.isCommercialUseAllowed());
        program.setUsageRestrictions(trimToNull(request.getUsageRestrictions()));
        program.setUpgradeEligible(request.isUpgradeEligible());

        vehicleProgramRepository.save(program);
    }

    private void saveRentalRules(Vehicle vehicle, RentalRulesDto request) {
        VehicleRentalRules rules = vehicleRentalRulesRepository.findByVehicleId(vehicle.getId()).orElse(null);
        if (rules == null) {
            rules = new VehicleRentalRules();
            rules.setVehicle(vehicle);
        }

        rules.setHelmetIncluded(request.isHelmetIncluded());
        rules.setHelmetCount(request.isHelmetIncluded() ? request.getHelmetCount() : null);
        rules.setRoadsideAssistanceAvailable(request.isRoadsideAssistanceAvailable());
        rules.setRoadsideAssistanceInfo(trimToNull(request.getRoadsideAssistanceInfo()));
        rules.setMinimumRenterAge(request.getMinimumRenterAge());
        rules.setRequiredLicenceCategory(request.getRequiredLicenceCategory());
        rules.setGeographicRestrictions(trimToNull(request.getGeographicRestrictions()));
        rules.setPickupReturnConditions(trimToNull(request.getPickupReturnConditions()));
        rules.setRentalRestrictions(trimToNull(request.getRentalRestrictions()));
        rules.setOwnerInstructions(trimToNull(request.getOwnerInstructions()));
        rules.setInsuranceNotes(trimToNull(request.getInsuranceNotes()));

        vehicleRentalRulesRepository.save(rules);
    }

    private void saveEvSpecification(Vehicle vehicle, EvSpecificationDto request) {
        EvSpecification ev = evSpecificationRepository.findByVehicleId(vehicle.getId()).orElse(null);
        if (ev == null) {
            ev = new EvSpecification();
            ev.setVehicle(vehicle);
        }

        ev.setBatteryCapacityKwh(request.getBatteryCapacityKwh());
        ev.setBatteryHealthPercent(request.getBatteryHealthPercent());
        ev.setEstimatedRangeKm(request.getEstimatedRangeKm());
        ev.setChargingTimeHours(request.getChargingTimeHours());
        ev.setChargingConnectorType(trimToNull(request.getChargingConnectorType()));
        ev.setChargingRequirements(trimToNull(request.getChargingRequirements()));
        ev.setEnergyConsumptionWhPerKm(request.getEnergyConsumptionWhPerKm());

        evSpecificationRepository.save(ev);
    }

    private void replaceAccessories(Vehicle vehicle, List<AccessoryDto> requests) {
        vehicleAccessoryRepository.deleteByVehicleId(vehicle.getId());

        for (AccessoryDto request : requests) {
            VehicleAccessory accessory = new VehicleAccessory();
            accessory.setVehicle(vehicle);
            accessory.setName(request.getName().trim());
            accessory.setIncludedFree(request.isIncludedFree());
            accessory.setExtraCharge(request.isIncludedFree() ? null : request.getExtraCharge());
            vehicleAccessoryRepository.save(accessory);
        }
    }

    // ================================================================ helpers

    private VehicleOwnerResponse buildOwnerResponse(Vehicle vehicle) {
        Long vehicleId = vehicle.getId();
        return VehicleOwnerResponse.from(
                vehicle,
                vehiclePricingRepository.findByVehicleId(vehicleId).orElse(null),
                vehicleProgramRepository.findByVehicleId(vehicleId).orElse(null),
                vehicleRentalRulesRepository.findByVehicleId(vehicleId).orElse(null),
                evSpecificationRepository.findByVehicleId(vehicleId).orElse(null),
                vehicleAccessoryRepository.findByVehicleId(vehicleId),
                vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(vehicleId),
                vehicleDocumentRepository.findByVehicleId(vehicleId));
    }

    private boolean isCriticalChange(Vehicle vehicle, VehicleRequest request, String newRegistrationNumber) {
        return !vehicle.getRegistrationNumber().equals(newRegistrationNumber)
                || vehicle.getCategory() != request.getCategory()
                || vehicle.getFuelType() != request.getFuelType()
                || !vehicle.getManufacturingYear().equals(request.getManufacturingYear())
                || !vehicle.getBrand().equalsIgnoreCase(request.getBrand().trim())
                || !vehicle.getModel().equalsIgnoreCase(request.getModel().trim());
    }

    // MH 12-AB 1234 and mh12ab1234 become the same value, MH12AB1234
    private String normalizeRegistrationNumber(String raw) {
        String normalized = raw.replaceAll("[\\s\\-]", "").toUpperCase(Locale.ROOT);
        if (normalized.length() < 6 || normalized.length() > 15) {
            throw new InvalidVehicleDataException(
                    "Registration number must be 6 to 15 characters after removing spaces and hyphens");
        }
        return normalized;
    }

    private Set<String> cleanFeatures(Set<String> raw) {
        Map<String, String> unique = new LinkedHashMap<>();
        for (String feature : raw) {
            if (feature == null) {
                continue;
            }
            String trimmed = feature.trim();
            if (!trimmed.isEmpty()) {
                unique.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }
        return new LinkedHashSet<>(unique.values());
    }

    private void recordHistory(Vehicle vehicle, HistoryEventType eventType, AuthenticatedUser user,
                               VerificationStatus fromVerification, VerificationStatus toVerification,
                               ListingStatus fromListing, ListingStatus toListing, String remarks) {
        recordHistory(vehicle, eventType, user.getUserId(), ActorRole.OWNER,
                fromVerification, toVerification, fromListing, toListing, remarks);
    }

    public void recordHistory(Vehicle vehicle, HistoryEventType eventType, Long actorUserId, ActorRole actorRole,
                              VerificationStatus fromVerification, VerificationStatus toVerification,
                              ListingStatus fromListing, ListingStatus toListing, String remarks) {
        VehicleStatusHistory history = new VehicleStatusHistory();
        history.setVehicle(vehicle);
        history.setEventType(eventType);
        history.setActorUserId(actorUserId);
        history.setActorRole(actorRole);
        history.setFromVerificationStatus(fromVerification);
        history.setToVerificationStatus(toVerification);
        history.setFromListingStatus(fromListing);
        history.setToListingStatus(toListing);
        history.setRemarks(remarks);
        vehicleStatusHistoryRepository.save(history);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
