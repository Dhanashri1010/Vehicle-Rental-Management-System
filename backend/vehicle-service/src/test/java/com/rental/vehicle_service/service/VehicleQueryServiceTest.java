package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.response.PageResponse;
import com.rental.vehicle_service.dto.response.VehicleOwnerResponse;
import com.rental.vehicle_service.dto.response.VehicleSummaryResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.repository.EvSpecificationRepository;
import com.rental.vehicle_service.repository.VehicleAccessoryRepository;
import com.rental.vehicle_service.repository.VehicleDocumentRepository;
import com.rental.vehicle_service.repository.VehiclePhotoRepository;
import com.rental.vehicle_service.repository.VehiclePricingRepository;
import com.rental.vehicle_service.repository.VehicleProgramRepository;
import com.rental.vehicle_service.repository.VehicleRentalRulesRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleQueryServiceTest {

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

    @InjectMocks
    private VehicleQueryService vehicleQueryService;

    private AuthenticatedUser ownerUser;

    @BeforeEach
    void setUp() {
        ownerUser = new AuthenticatedUser(42L, "owner@example.com", Set.of("OWNER"), "jwt-token");
    }

    @Test
    void getOwnerVehicle_ownedVehicle_returnsOwnerResponse() {
        Vehicle vehicle = buildSavedVehicle(10L, 42L);
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
        when(vehiclePricingRepository.findByVehicleId(10L)).thenReturn(Optional.empty());
        when(vehicleProgramRepository.findByVehicleId(10L)).thenReturn(Optional.empty());
        when(vehicleRentalRulesRepository.findByVehicleId(10L)).thenReturn(Optional.empty());
        when(evSpecificationRepository.findByVehicleId(10L)).thenReturn(Optional.empty());
        when(vehicleAccessoryRepository.findByVehicleId(10L)).thenReturn(List.of());
        when(vehiclePhotoRepository.findByVehicleIdOrderBySortOrderAsc(10L)).thenReturn(List.of());
        when(vehicleDocumentRepository.findByVehicleId(10L)).thenReturn(List.of());

        VehicleOwnerResponse response = vehicleQueryService.getOwnerVehicle(ownerUser, 10L);

        assertEquals(10L, response.getId());
        assertEquals("MH12AB1234", response.getRegistrationNumber());
    }

    @Test
    void getOwnerVehicle_differentOwner_throwsUnauthorizedVehicleAccessException() {
        Vehicle vehicle = buildSavedVehicle(10L, 999L);
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));

        assertThrows(UnauthorizedVehicleAccessException.class,
                () -> vehicleQueryService.getOwnerVehicle(ownerUser, 10L));
    }

    @Test
    void listOwnerVehicles_validPagination_returnsPage() {
        Vehicle vehicle = buildSavedVehicle(10L, 42L);
        Pageable expectedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        when(vehicleRepository.findByOwnerId(eq(42L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(vehicle), expectedPageable, 1));

        PageResponse<VehicleSummaryResponse> result = vehicleQueryService.listOwnerVehicles(
                ownerUser, null, null, 0, 10, "createdAt", "desc");

        assertEquals(1, result.getContent().size());
        assertEquals("Honda Activa", result.getContent().get(0).getName());
    }

    @Test
    void listOwnerVehicles_invalidSortField_throwsInvalidVehicleDataException() {
        assertThrows(InvalidVehicleDataException.class, () ->
                vehicleQueryService.listOwnerVehicles(ownerUser, null, null, 0, 10, "ownerId", "desc"));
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
