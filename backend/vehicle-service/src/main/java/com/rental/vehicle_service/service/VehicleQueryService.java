package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.response.PageResponse;
import com.rental.vehicle_service.dto.response.PublicVehicleSummaryResponse;
import com.rental.vehicle_service.dto.response.VehicleOwnerResponse;
import com.rental.vehicle_service.dto.response.VehiclePublicResponse;
import com.rental.vehicle_service.dto.response.VehicleStatusHistoryResponse;
import com.rental.vehicle_service.dto.response.VehicleSummaryResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleStatusHistory;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VehicleQueryService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> SORTABLE_FIELDS =
            Set.of("createdAt", "updatedAt", "name", "brand", "city", "manufacturingYear");

    private final VehicleRepository vehicleRepository;
    private final VehiclePricingRepository vehiclePricingRepository;
    private final VehicleProgramRepository vehicleProgramRepository;
    private final VehicleRentalRulesRepository vehicleRentalRulesRepository;
    private final EvSpecificationRepository evSpecificationRepository;
    private final VehicleAccessoryRepository vehicleAccessoryRepository;
    private final VehiclePhotoRepository vehiclePhotoRepository;
    private final VehicleDocumentRepository vehicleDocumentRepository;
    private final VehicleStatusHistoryRepository vehicleStatusHistoryRepository;

    @Transactional(readOnly = true)
    public VehicleOwnerResponse getOwnerVehicle(AuthenticatedUser user, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));

        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }

        return buildOwnerResponse(vehicle);
    }

    @Transactional(readOnly = true)
    public VehicleOwnerResponse getAdminVehicle(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        return buildOwnerResponse(vehicle);
    }

    @Transactional(readOnly = true)
    public VehicleOwnerResponse buildOwnerResponse(Vehicle vehicle) {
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

    @Transactional(readOnly = true)
    public List<VehicleStatusHistoryResponse> getOwnerVehicleHistory(AuthenticatedUser user, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));

        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }

        return toHistoryResponses(vehicleStatusHistoryRepository.findByVehicleIdOrderByCreatedAtDesc(vehicleId));
    }

    @Transactional(readOnly = true)
    public List<VehicleStatusHistoryResponse> getAdminVehicleHistory(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new VehicleNotFoundException(vehicleId);
        }
        return toHistoryResponses(vehicleStatusHistoryRepository.findByVehicleIdOrderByCreatedAtDesc(vehicleId));
    }

    private List<VehicleStatusHistoryResponse> toHistoryResponses(List<VehicleStatusHistory> historyList) {
        return historyList.stream()
                .map(VehicleStatusHistoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleSummaryResponse> listAdminVehicles(ListingStatus listingStatus,
                                                                  VerificationStatus verificationStatus,
                                                                  int page,
                                                                  int size,
                                                                  String sortBy,
                                                                  String direction) {
        Pageable pageable = buildPageable(page, size, sortBy, direction);
        Page<Vehicle> resultPage;

        if (listingStatus != null && verificationStatus != null) {
            resultPage = vehicleRepository.findByListingStatusAndVerificationStatus(
                    listingStatus, verificationStatus, pageable);
        } else if (listingStatus != null) {
            resultPage = vehicleRepository.findByListingStatus(listingStatus, pageable);
        } else if (verificationStatus != null) {
            resultPage = vehicleRepository.findByVerificationStatus(verificationStatus, pageable);
        } else {
            resultPage = vehicleRepository.findAll(pageable);
        }

        return PageResponse.from(resultPage.map(VehicleSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public PageResponse<PublicVehicleSummaryResponse> searchPublicVehicles(String city,
                                                                           String area,
                                                                           VehicleCategory category,
                                                                           String brand,
                                                                           FuelType fuelType,
                                                                           TransmissionType transmission,
                                                                           BigDecimal minDailyPrice,
                                                                           BigDecimal maxDailyPrice,
                                                                           Boolean electric,
                                                                           Integer minRangeKm,
                                                                           int page,
                                                                           int size,
                                                                           String sortBy,
                                                                           String direction) {
        if (minDailyPrice != null && maxDailyPrice != null && minDailyPrice.compareTo(maxDailyPrice) > 0) {
            throw new InvalidVehicleDataException("Minimum daily price cannot be greater than maximum daily price");
        }

        Pageable pageable = buildPageable(page, size, sortBy, direction);
        Page<Vehicle> resultPage = vehicleRepository.searchPublicVehicles(
                trimToNull(city),
                trimToNull(area),
                category,
                trimToNull(brand),
                fuelType,
                transmission,
                minDailyPrice,
                maxDailyPrice,
                electric,
                minRangeKm,
                pageable);

        List<PublicVehicleSummaryResponse> summaries = new ArrayList<>();
        for (Vehicle vehicle : resultPage.getContent()) {
            Long vehicleId = vehicle.getId();
            summaries.add(PublicVehicleSummaryResponse.from(
                    vehicle,
                    vehiclePricingRepository.findByVehicleId(vehicleId).orElse(null),
                    evSpecificationRepository.findByVehicleId(vehicleId).orElse(null),
                    vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(vehicleId)));
        }
        return PageResponse.of(resultPage, summaries);
    }

    @Transactional(readOnly = true)
    public VehiclePublicResponse getPublicVehicle(Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));

        if (vehicle.getVerificationStatus() != VerificationStatus.APPROVED
                || vehicle.getListingStatus() != ListingStatus.ACTIVE) {
            throw new VehicleNotFoundException(vehicleId);
        }

        return VehiclePublicResponse.from(
                vehicle,
                vehiclePricingRepository.findByVehicleId(vehicleId).orElse(null),
                vehicleProgramRepository.findByVehicleId(vehicleId).orElse(null),
                vehicleRentalRulesRepository.findByVehicleId(vehicleId).orElse(null),
                evSpecificationRepository.findByVehicleId(vehicleId).orElse(null),
                vehicleAccessoryRepository.findByVehicleId(vehicleId),
                vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(vehicleId));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional(readOnly = true)
    public PageResponse<VehicleSummaryResponse> listOwnerVehicles(AuthenticatedUser user,
                                                                  ListingStatus listingStatus,
                                                                  VerificationStatus verificationStatus,
                                                                  int page,
                                                                  int size,
                                                                  String sortBy,
                                                                  String direction) {
        Pageable pageable = buildPageable(page, size, sortBy, direction);
        Long ownerId = user.getUserId();
        Page<Vehicle> resultPage;

        if (listingStatus != null && verificationStatus != null) {
            resultPage = vehicleRepository.findByOwnerIdAndListingStatusAndVerificationStatus(
                    ownerId, listingStatus, verificationStatus, pageable);
        } else if (listingStatus != null) {
            resultPage = vehicleRepository.findByOwnerIdAndListingStatus(ownerId, listingStatus, pageable);
        } else if (verificationStatus != null) {
            resultPage = vehicleRepository.findByOwnerIdAndVerificationStatus(ownerId, verificationStatus, pageable);
        } else {
            resultPage = vehicleRepository.findByOwnerId(ownerId, pageable);
        }

        return PageResponse.from(resultPage.map(VehicleSummaryResponse::from));
    }

    // Only a safe list of sort fields is accepted, and the page size is capped
    private Pageable buildPageable(int page, int size, String sortBy, String direction) {
        if (page < 0) {
            throw new InvalidVehicleDataException("Page number cannot be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidVehicleDataException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!SORTABLE_FIELDS.contains(sortBy)) {
            throw new InvalidVehicleDataException("Sorting is allowed only by: " + String.join(", ", SORTABLE_FIELDS));
        }

        Sort.Direction sortDirection;
        if ("asc".equalsIgnoreCase(direction)) {
            sortDirection = Sort.Direction.ASC;
        } else if ("desc".equalsIgnoreCase(direction)) {
            sortDirection = Sort.Direction.DESC;
        } else {
            throw new InvalidVehicleDataException("Sort direction must be asc or desc");
        }

        // "id" is added last so that vehicles with the same value always appear in a stable order
        return PageRequest.of(page, size, Sort.by(sortDirection, sortBy, "id"));
    }
}
