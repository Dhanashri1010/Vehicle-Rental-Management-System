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
import com.rental.vehicle_service.repository.VehicleDocumentRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminVehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private VehicleDocumentRepository vehicleDocumentRepository;
    @Mock
    private IdentityVerificationService identityVerificationService;
    @Mock
    private VehicleService vehicleService;
    @Mock
    private VehicleQueryService vehicleQueryService;

    @InjectMocks
    private AdminVehicleService adminVehicleService;

    private AuthenticatedUser adminUser;
    private Vehicle pendingEv;

    @BeforeEach
    void setUp() {
        adminUser = new AuthenticatedUser(99L, "admin@example.com", Set.of("ADMIN"), "admin-jwt");
        pendingEv = new Vehicle();
        pendingEv.setId(20L);
        pendingEv.setFuelType(FuelType.ELECTRIC);
        pendingEv.setVerificationStatus(VerificationStatus.PENDING);
        pendingEv.setListingStatus(ListingStatus.DRAFT);
    }

    @Test
    void approveVehicle_allDocsVerified_setsApprovedAndRecordsHistory() {
        VehicleDocument rc = verifiedDoc(DocumentType.REGISTRATION_CERTIFICATE);
        VehicleDocument ins = verifiedDoc(DocumentType.INSURANCE);

        when(vehicleRepository.findById(20L)).thenReturn(Optional.of(pendingEv));
        when(vehicleDocumentRepository.findByVehicleId(20L)).thenReturn(List.of(rc, ins));
        when(vehicleQueryService.buildOwnerResponse(pendingEv)).thenReturn(new VehicleOwnerResponse());

        adminVehicleService.approveVehicle(adminUser, 20L, new AdminDecisionRequest());

        verify(identityVerificationService).requireRole(adminUser, "ADMIN");
        assertEquals(VerificationStatus.APPROVED, pendingEv.getVerificationStatus());
        verify(vehicleService).recordHistory(pendingEv, HistoryEventType.APPROVED, 99L, ActorRole.ADMIN,
                VerificationStatus.PENDING, VerificationStatus.APPROVED,
                ListingStatus.DRAFT, ListingStatus.DRAFT, "Vehicle approved by admin");
    }

    @Test
    void approveVehicle_unverifiedDocs_throwsInvalidVehicleStatusException() {
        when(vehicleRepository.findById(20L)).thenReturn(Optional.of(pendingEv));
        when(vehicleDocumentRepository.findByVehicleId(20L)).thenReturn(List.of());

        assertThrows(InvalidVehicleStatusException.class,
                () -> adminVehicleService.approveVehicle(adminUser, 20L, null));
    }

    @Test
    void rejectVehicle_blankReason_throwsInvalidVehicleDataException() {
        when(vehicleRepository.findById(20L)).thenReturn(Optional.of(pendingEv));

        AdminDecisionRequest req = new AdminDecisionRequest();
        req.setReason("   ");
        assertThrows(InvalidVehicleDataException.class,
                () -> adminVehicleService.rejectVehicle(adminUser, 20L, req));
    }

    private VehicleDocument verifiedDoc(DocumentType type) {
        VehicleDocument doc = new VehicleDocument();
        doc.setDocumentType(type);
        doc.setStatus(DocumentStatus.VERIFIED);
        return doc;
    }
}
