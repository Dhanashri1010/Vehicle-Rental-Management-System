package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.PricingDto;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.enums.CancellationPolicy;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.exception.InvalidVehiclePricingException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.repository.VehiclePricingRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehiclePricingServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private VehiclePricingRepository vehiclePricingRepository;
    @Mock
    private IdentityVerificationService identityVerificationService;

    @InjectMocks
    private VehiclePricingService vehiclePricingService;

    private AuthenticatedUser ownerUser;

    @BeforeEach
    void setUp() {
        ownerUser = new AuthenticatedUser(42L, "owner@example.com", Set.of("OWNER"), "jwt-token");
    }

    @Test
    void updatePricing_validRequest_appliesDefaultsAndSaves() {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(10L);
        vehicle.setOwnerId(42L);
        vehicle.setListingStatus(ListingStatus.DRAFT);

        PricingDto request = new PricingDto();
        request.setDailyPrice(new BigDecimal("500.00"));

        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));
        when(vehiclePricingRepository.findByVehicleId(10L)).thenReturn(Optional.empty());
        when(vehiclePricingRepository.save(any(VehiclePricing.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PricingDto result = vehiclePricingService.updatePricing(ownerUser, 10L, request);

        verify(identityVerificationService).requireRole(ownerUser, "OWNER");
        assertEquals(new BigDecimal("500.00"), result.getDailyPrice());
        assertEquals(BigDecimal.ZERO, result.getSecurityDeposit());
        assertEquals(1, result.getMinRentalHours());
        assertEquals(CancellationPolicy.MODERATE, result.getCancellationPolicy());
    }

    @Test
    void updatePricing_noPricesProvided_throwsInvalidVehiclePricingException() {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(10L);
        vehicle.setOwnerId(42L);
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));

        assertThrows(InvalidVehiclePricingException.class,
                () -> vehiclePricingService.updatePricing(ownerUser, 10L, new PricingDto()));
        verify(identityVerificationService).requireRole(ownerUser, "OWNER");
    }

    @Test
    void updatePricing_differentOwner_throwsUnauthorizedVehicleAccessException() {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(10L);
        vehicle.setOwnerId(999L);
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));

        assertThrows(UnauthorizedVehicleAccessException.class,
                () -> vehiclePricingService.updatePricing(ownerUser, 10L, new PricingDto()));
    }

    @Test
    void updatePricing_archivedVehicle_throwsInvalidVehicleStatusException() {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(10L);
        vehicle.setOwnerId(42L);
        vehicle.setListingStatus(ListingStatus.ARCHIVED);
        when(vehicleRepository.findById(10L)).thenReturn(Optional.of(vehicle));

        assertThrows(InvalidVehicleStatusException.class,
                () -> vehiclePricingService.updatePricing(ownerUser, 10L, new PricingDto()));
    }
}
