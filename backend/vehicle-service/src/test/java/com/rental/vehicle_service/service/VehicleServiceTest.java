package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.AccessoryDto;
import com.rental.vehicle_service.dto.PricingDto;
import com.rental.vehicle_service.dto.request.CreateVehicleRequest;
import com.rental.vehicle_service.dto.request.VehicleRequest;
import com.rental.vehicle_service.dto.response.VehicleOwnerResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.entity.VehicleStatusHistory;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.DuplicateVehicleException;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private VehiclePricingRepository vehiclePricingRepository;
    @Mock
    private VehicleProgramRepository vehicleProgramRepository;
    @Mock
    private VehicleRentalRulesRepository vehicleRentalRulesRepository;
    @Mock
    private EvSpecificationRepository evSpecificationRepository;
    @Mock
    private VehicleAccessoryRepository vehicleAccessoryRepository;
    @Mock
    private VehiclePhotoRepository vehiclePhotoRepository;
    @Mock
    private VehicleDocumentRepository vehicleDocumentRepository;
    @Mock
    private VehicleStatusHistoryRepository vehicleStatusHistoryRepository;
    @Mock
    private IdentityVerificationService identityVerificationService;
    @Mock
    private VehiclePricingService vehiclePricingService;

    @InjectMocks
    private VehicleService vehicleService;

    private AuthenticatedUser ownerUser;

    @BeforeEach
    void setUp() {
        ownerUser = new AuthenticatedUser(42L, "owner@example.com", Set.of("OWNER"), "jwt-token");
    }

    @Test
    void createVehicle_verifiesOwnerRole_normalizesRegNumber_andSavesHistory() {
        CreateVehicleRequest request = buildCreateRequest();
        when(vehicleRepository.existsByRegistrationNumber("MH12AB1234")).thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> {
            Vehicle saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });
        when(vehiclePricingRepository.findByVehicleId(10L)).thenReturn(Optional.of(new VehiclePricing()));
        when(vehicleAccessoryRepository.findByVehicleId(10L)).thenReturn(List.of());
        when(vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(10L)).thenReturn(List.of());
        when(vehicleDocumentRepository.findByVehicleId(10L)).thenReturn(List.of());

        VehicleOwnerResponse response = vehicleService.createVehicle(ownerUser, request);

        verify(identityVerificationService).requireRole(ownerUser, "OWNER");
        verify(vehiclePricingService).validatePricing(request.getPricing());
        verify(vehiclePricingService).validateAndSavePricing(any(Vehicle.class), any(PricingDto.class));
        verify(vehicleStatusHistoryRepository).save(any(VehicleStatusHistory.class));
        assertEquals(10L, response.getId());
        assertEquals("MH12AB1234", response.getRegistrationNumber());
        assertEquals(VerificationStatus.NOT_SUBMITTED, response.getVerificationStatus());
        assertEquals(ListingStatus.DRAFT, response.getListingStatus());
    }

    @Test
    void createVehicle_duplicateRegistration_throwsDuplicateVehicleException() {
        CreateVehicleRequest request = buildCreateRequest();
        when(vehicleRepository.existsByRegistrationNumber("MH12AB1234")).thenReturn(true);

        assertThrows(DuplicateVehicleException.class, () -> vehicleService.createVehicle(ownerUser, request));
        verify(identityVerificationService).requireRole(ownerUser, "OWNER");
    }

    @Test
    void createVehicle_electricCategoryWithPetrolFuel_throwsInvalidVehicleDataException() {
        CreateVehicleRequest request = buildCreateRequest();
        request.setCategory(VehicleCategory.ELECTRIC_SCOOTER);
        request.setFuelType(FuelType.PETROL);

        assertThrows(InvalidVehicleDataException.class, () -> vehicleService.createVehicle(ownerUser, request));
    }

    @Test
    void updateVehicle_differentOwner_throwsUnauthorizedVehicleAccessException() {
        Vehicle existing = buildSavedVehicle(10L, 999L);
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(existing));

        assertThrows(UnauthorizedVehicleAccessException.class,
                () -> vehicleService.updateVehicle(ownerUser, 10L, buildCreateRequest()));
    }

    @Test
    void updateVehicle_criticalChangeOnApprovedVehicle_resetsToPendingAndInactive() {
        Vehicle existing = buildSavedVehicle(10L, 42L);
        existing.setVerificationStatus(VerificationStatus.APPROVED);
        existing.setListingStatus(ListingStatus.ACTIVE);

        VehicleRequest request = buildCreateRequest();
        request.setModel("Activa 125");

        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(vehicleRepository.existsByRegistrationNumberAndIdNot("MH12AB1234", 10L)).thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(vehicleAccessoryRepository.findByVehicleId(10L)).thenReturn(List.of());
        when(vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(10L)).thenReturn(List.of());
        when(vehicleDocumentRepository.findByVehicleId(10L)).thenReturn(List.of());

        VehicleOwnerResponse response = vehicleService.updateVehicle(ownerUser, 10L, request);

        verify(identityVerificationService).requireRole(ownerUser, "OWNER");
        assertEquals(VerificationStatus.PENDING, response.getVerificationStatus());
        assertEquals(ListingStatus.INACTIVE, response.getListingStatus());

        ArgumentCaptor<VehicleStatusHistory> historyCaptor = ArgumentCaptor.forClass(VehicleStatusHistory.class);
        verify(vehicleStatusHistoryRepository).save(historyCaptor.capture());
        assertNotNull(historyCaptor.getValue());
    }

    @Test
    void updateVehicle_pendingVerification_throwsInvalidVehicleStatusException() {
        Vehicle existing = buildSavedVehicle(10L, 42L);
        existing.setVerificationStatus(VerificationStatus.PENDING);
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(existing));

        assertThrows(InvalidVehicleStatusException.class,
                () -> vehicleService.updateVehicle(ownerUser, 10L, buildCreateRequest()));
    }

    private CreateVehicleRequest buildCreateRequest() {
        CreateVehicleRequest request = new CreateVehicleRequest();
        request.setName("Honda Activa");
        request.setCategory(VehicleCategory.SCOOTER);
        request.setBrand("Honda");
        request.setModel("Activa 6G");
        request.setManufacturingYear(2023);
        request.setRegistrationNumber("mh 12-ab 1234");
        request.setFuelType(FuelType.PETROL);
        request.setTransmission(TransmissionType.AUTOMATIC);
        request.setSeatingCapacity(2);
        request.setColour("White");
        request.setCity("Pune");
        request.setArea("Kothrud");
        request.setPickupAddress("Near Metro Station, Kothrud, Pune");

        AccessoryDto helmet = new AccessoryDto();
        helmet.setName("Helmet");
        helmet.setIncludedFree(true);
        request.setAccessories(List.of(helmet));

        PricingDto pricing = new PricingDto();
        pricing.setDailyPrice(new BigDecimal("450.00"));
        request.setPricing(pricing);

        return request;
    }

    private Vehicle buildSavedVehicle(Long id, Long ownerId) {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(id);
        vehicle.setOwnerId(ownerId);
        vehicle.setName("Honda Activa");
        vehicle.setCategory(VehicleCategory.SCOOTER);
        vehicle.setBrand("Honda");
        vehicle.setModel("Activa 6G");
        vehicle.setManufacturingYear(2023);
        vehicle.setRegistrationNumber("MH12AB1234");
        vehicle.setFuelType(FuelType.PETROL);
        vehicle.setTransmission(TransmissionType.AUTOMATIC);
        vehicle.setSeatingCapacity(2);
        vehicle.setColour("White");
        vehicle.setCity("Pune");
        vehicle.setArea("Kothrud");
        vehicle.setPickupAddress("Near Metro Station, Kothrud, Pune");
        return vehicle;
    }
}
