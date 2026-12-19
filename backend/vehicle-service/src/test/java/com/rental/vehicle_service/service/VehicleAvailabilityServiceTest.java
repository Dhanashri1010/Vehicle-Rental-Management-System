package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.request.AvailabilityBlockRequest;
import com.rental.vehicle_service.dto.response.AvailabilityCheckResponse;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.enums.BlockReason;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.repository.VehicleAvailabilityBlockRepository;
import com.rental.vehicle_service.repository.VehicleMaintenanceRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleAvailabilityServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private VehicleAvailabilityBlockRepository availabilityBlockRepository;
    @Mock
    private VehicleMaintenanceRepository maintenanceRepository;
    @Mock
    private IdentityVerificationService identityVerificationService;

    @InjectMocks
    private VehicleAvailabilityService availabilityService;

    private AuthenticatedUser ownerUser;
    private Vehicle activeVehicle;

    @BeforeEach
    void setUp() {
        ownerUser = new AuthenticatedUser(10L, "owner@example.com", Set.of("OWNER"), "token");
        activeVehicle = new Vehicle();
        activeVehicle.setId(5L);
        activeVehicle.setOwnerId(10L);
        activeVehicle.setVerificationStatus(VerificationStatus.APPROVED);
        activeVehicle.setListingStatus(ListingStatus.ACTIVE);
    }

    @Test
    void addBlock_overlappingPeriod_throwsInvalidVehicleStatusException() {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(1, ChronoUnit.DAYS);
        AvailabilityBlockRequest request = new AvailabilityBlockRequest();
        request.setStartTime(start);
        request.setEndTime(end);
        request.setReason(BlockReason.PERSONAL_USE);

        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(activeVehicle));
        when(availabilityBlockRepository.countOverlapping(5L, start, end)).thenReturn(1L);

        assertThrows(InvalidVehicleStatusException.class,
                () -> availabilityService.addBlock(ownerUser, 5L, request));
    }

    @Test
    void checkAvailability_endBeforeStart_throwsInvalidVehicleDataException() {
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);
        Instant end = start.minus(1, ChronoUnit.HOURS);

        assertThrows(InvalidVehicleDataException.class,
                () -> availabilityService.checkAvailability(5L, start, end));
    }

    @Test
    void checkAvailability_noBlocksOrMaintenance_returnsAvailableTrue() {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.DAYS);

        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(activeVehicle));
        when(availabilityBlockRepository.countOverlapping(5L, start, end)).thenReturn(0L);
        when(maintenanceRepository.countOverlapping(eq(5L), anyCollection(), eq(start), eq(end))).thenReturn(0L);

        AvailabilityCheckResponse response = availabilityService.checkAvailability(5L, start, end);
        assertTrue(response.isAvailable());
    }

    @Test
    void checkAvailability_activeMaintenance_returnsAvailableFalse() {
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        Instant end = start.plus(2, ChronoUnit.DAYS);

        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(activeVehicle));
        when(availabilityBlockRepository.countOverlapping(5L, start, end)).thenReturn(0L);
        when(maintenanceRepository.countOverlapping(eq(5L), anyCollection(), eq(start), eq(end))).thenReturn(1L);

        AvailabilityCheckResponse response = availabilityService.checkAvailability(5L, start, end);
        assertFalse(response.isAvailable());
    }
}
