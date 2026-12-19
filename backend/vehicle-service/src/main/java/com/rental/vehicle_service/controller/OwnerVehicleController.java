package com.rental.vehicle_service.controller;

import com.rental.vehicle_service.dto.PricingDto;
import com.rental.vehicle_service.dto.request.AvailabilityBlockRequest;
import com.rental.vehicle_service.dto.request.CreateVehicleRequest;
import com.rental.vehicle_service.dto.request.DamageRecordRequest;
import com.rental.vehicle_service.dto.request.DamageUpdateRequest;
import com.rental.vehicle_service.dto.request.MaintenanceRequest;
import com.rental.vehicle_service.dto.request.MaintenanceStatusRequest;
import com.rental.vehicle_service.dto.request.VehicleRequest;
import com.rental.vehicle_service.dto.response.AvailabilityBlockResponse;
import com.rental.vehicle_service.dto.response.DamageRecordResponse;
import com.rental.vehicle_service.dto.response.DocumentResponse;
import com.rental.vehicle_service.dto.response.MaintenanceResponse;
import com.rental.vehicle_service.dto.response.PageResponse;
import com.rental.vehicle_service.dto.response.PhotoResponse;
import com.rental.vehicle_service.dto.response.StoredFileResource;
import com.rental.vehicle_service.dto.response.VehicleOwnerResponse;
import com.rental.vehicle_service.dto.response.VehicleStatusHistoryResponse;
import com.rental.vehicle_service.dto.response.VehicleSummaryResponse;
import com.rental.vehicle_service.enums.DocumentType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.PhotoType;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.security.AuthenticatedUser;
import com.rental.vehicle_service.service.VehicleAvailabilityService;
import com.rental.vehicle_service.service.VehicleDamageService;
import com.rental.vehicle_service.service.VehicleDocumentService;
import com.rental.vehicle_service.service.VehicleMaintenanceService;
import com.rental.vehicle_service.service.VehiclePhotoService;
import com.rental.vehicle_service.service.VehiclePricingService;
import com.rental.vehicle_service.service.VehicleQueryService;
import com.rental.vehicle_service.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/owner/vehicles")
@RequiredArgsConstructor
public class OwnerVehicleController {

    private final VehicleService vehicleService;
    private final VehicleQueryService vehicleQueryService;
    private final VehiclePricingService vehiclePricingService;
    private final VehiclePhotoService vehiclePhotoService;
    private final VehicleDocumentService vehicleDocumentService;
    private final VehicleAvailabilityService vehicleAvailabilityService;
    private final VehicleMaintenanceService vehicleMaintenanceService;
    private final VehicleDamageService vehicleDamageService;

    // Register a new vehicle (it starts as a private draft)
    @PostMapping
    public ResponseEntity<VehicleOwnerResponse> createVehicle(@AuthenticationPrincipal AuthenticatedUser user,
                                                              @Valid @RequestBody CreateVehicleRequest request) {
        VehicleOwnerResponse response = vehicleService.createVehicle(user, request);
        return ResponseEntity.created(URI.create("/api/owner/vehicles/" + response.getId())).body(response);
    }

    // The caller's own vehicles, one page at a time
    @GetMapping
    public PageResponse<VehicleSummaryResponse> listMyVehicles(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) ListingStatus listingStatus,
            @RequestParam(required = false) VerificationStatus verificationStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return vehicleQueryService.listOwnerVehicles(
                user, listingStatus, verificationStatus, page, size, sortBy, direction);
    }

    @GetMapping("/{vehicleId}")
    public VehicleOwnerResponse getMyVehicle(@AuthenticationPrincipal AuthenticatedUser user,
                                             @PathVariable Long vehicleId) {
        return vehicleQueryService.getOwnerVehicle(user, vehicleId);
    }

    @PutMapping("/{vehicleId}")
    public VehicleOwnerResponse updateMyVehicle(@AuthenticationPrincipal AuthenticatedUser user,
                                                @PathVariable Long vehicleId,
                                                @Valid @RequestBody VehicleRequest request) {
        return vehicleService.updateVehicle(user, vehicleId, request);
    }

    @PutMapping("/{vehicleId}/pricing")
    public PricingDto updatePricing(@AuthenticationPrincipal AuthenticatedUser user,
                                    @PathVariable Long vehicleId,
                                    @Valid @RequestBody PricingDto request) {
        return vehiclePricingService.updatePricing(user, vehicleId, request);
    }

    // ---------------------------------------------------------------- lifecycle and history

    @PostMapping("/{vehicleId}/submit")
    public VehicleOwnerResponse submitForVerification(@AuthenticationPrincipal AuthenticatedUser user,
                                                      @PathVariable Long vehicleId) {
        return vehicleService.submitForVerification(user, vehicleId);
    }

    @PostMapping("/{vehicleId}/activate")
    public VehicleOwnerResponse activateVehicle(@AuthenticationPrincipal AuthenticatedUser user,
                                                @PathVariable Long vehicleId) {
        return vehicleService.activateVehicle(user, vehicleId);
    }

    @PostMapping("/{vehicleId}/deactivate")
    public VehicleOwnerResponse deactivateVehicle(@AuthenticationPrincipal AuthenticatedUser user,
                                                  @PathVariable Long vehicleId) {
        return vehicleService.deactivateVehicle(user, vehicleId);
    }

    @PostMapping("/{vehicleId}/archive")
    public VehicleOwnerResponse archiveVehicle(@AuthenticationPrincipal AuthenticatedUser user,
                                               @PathVariable Long vehicleId) {
        return vehicleService.archiveVehicle(user, vehicleId);
    }

    @GetMapping("/{vehicleId}/history")
    public List<VehicleStatusHistoryResponse> getVehicleHistory(@AuthenticationPrincipal AuthenticatedUser user,
                                                                @PathVariable Long vehicleId) {
        return vehicleQueryService.getOwnerVehicleHistory(user, vehicleId);
    }

    // ---------------------------------------------------------------- photos

    @PostMapping(value = "/{vehicleId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoResponse> uploadPhoto(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "EXTERIOR") PhotoType photoType,
            @RequestParam(defaultValue = "false") boolean primaryPhoto,
            @RequestParam(required = false) Long damageRecordId) {

        PhotoResponse response = vehiclePhotoService.uploadPhoto(
                user, vehicleId, file, photoType, primaryPhoto, damageRecordId);
        return ResponseEntity.created(URI.create("/api/owner/vehicles/" + vehicleId + "/photos/" + response.getId()))
                .body(response);
    }

    @GetMapping("/{vehicleId}/photos")
    public List<PhotoResponse> listPhotos(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @RequestParam(defaultValue = "true") boolean includeDamage) {
        return vehiclePhotoService.listOwnerPhotos(user, vehicleId, includeDamage);
    }

    @GetMapping("/{vehicleId}/photos/{photoId}/file")
    public ResponseEntity<Resource> viewOwnerPhotoFile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long photoId) {
        StoredFileResource file = vehiclePhotoService.loadOwnerPhotoFile(user, vehicleId, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFileName() + "\"")
                .body(file.getResource());
    }

    @PatchMapping("/{vehicleId}/photos/{photoId}/primary")
    public PhotoResponse setPrimaryPhoto(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long photoId) {
        return vehiclePhotoService.setPrimaryPhoto(user, vehicleId, photoId);
    }

    @DeleteMapping("/{vehicleId}/photos/{photoId}")
    public ResponseEntity<Void> deletePhoto(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long photoId) {
        vehiclePhotoService.deletePhoto(user, vehicleId, photoId);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- documents

    @PostMapping(value = "/{vehicleId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> uploadDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentType") DocumentType documentType,
            @RequestParam(required = false) String documentNumber,
            @RequestParam(required = false) String issuerName,
            @RequestParam(required = false) String holderName,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate) {

        DocumentResponse response = vehicleDocumentService.uploadDocument(
                user, vehicleId, file, documentType, documentNumber, issuerName, holderName, expiryDate);
        return ResponseEntity.created(URI.create("/api/owner/vehicles/" + vehicleId + "/documents/" + response.getId()))
                .body(response);
    }

    @GetMapping("/{vehicleId}/documents")
    public List<DocumentResponse> listDocuments(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId) {
        return vehicleDocumentService.listOwnerDocuments(user, vehicleId);
    }

    @GetMapping("/{vehicleId}/documents/{documentId}/file")
    public ResponseEntity<Resource> downloadOwnerDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long documentId) {
        StoredFileResource file = vehicleDocumentService.loadOwnerDocumentFile(user, vehicleId, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getFileName() + "\"")
                .body(file.getResource());
    }

    @DeleteMapping("/{vehicleId}/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long documentId) {
        vehicleDocumentService.deleteDocument(user, vehicleId, documentId);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- availability blocks

    @PostMapping("/{vehicleId}/availability-blocks")
    public ResponseEntity<AvailabilityBlockResponse> addAvailabilityBlock(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @Valid @RequestBody AvailabilityBlockRequest request) {
        AvailabilityBlockResponse response = vehicleAvailabilityService.addBlock(user, vehicleId, request);
        return ResponseEntity.created(
                URI.create("/api/owner/vehicles/" + vehicleId + "/availability-blocks/" + response.getId()))
                .body(response);
    }

    @GetMapping("/{vehicleId}/availability-blocks")
    public List<AvailabilityBlockResponse> listAvailabilityBlocks(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId) {
        return vehicleAvailabilityService.listBlocks(user, vehicleId);
    }

    @DeleteMapping("/{vehicleId}/availability-blocks/{blockId}")
    public ResponseEntity<Void> removeAvailabilityBlock(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long blockId) {
        vehicleAvailabilityService.removeBlock(user, vehicleId, blockId);
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- maintenance

    @PostMapping("/{vehicleId}/maintenance")
    public ResponseEntity<MaintenanceResponse> addMaintenance(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @Valid @RequestBody MaintenanceRequest request) {
        MaintenanceResponse response = vehicleMaintenanceService.addMaintenance(user, vehicleId, request);
        return ResponseEntity.created(
                URI.create("/api/owner/vehicles/" + vehicleId + "/maintenance/" + response.getId()))
                .body(response);
    }

    @GetMapping("/{vehicleId}/maintenance")
    public List<MaintenanceResponse> listMaintenance(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId) {
        return vehicleMaintenanceService.listMaintenance(user, vehicleId);
    }

    @PatchMapping("/{vehicleId}/maintenance/{maintenanceId}/status")
    public MaintenanceResponse updateMaintenanceStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long maintenanceId,
            @Valid @RequestBody MaintenanceStatusRequest request) {
        return vehicleMaintenanceService.updateStatus(user, vehicleId, maintenanceId, request.getStatus());
    }

    @PostMapping("/{vehicleId}/maintenance/{maintenanceId}/complete")
    public MaintenanceResponse completeMaintenance(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long maintenanceId) {
        return vehicleMaintenanceService.completeMaintenance(user, vehicleId, maintenanceId);
    }

    // ---------------------------------------------------------------- damage records

    @PostMapping("/{vehicleId}/damage-records")
    public ResponseEntity<DamageRecordResponse> createDamageRecord(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @Valid @RequestBody DamageRecordRequest request) {
        DamageRecordResponse response = vehicleDamageService.createDamageRecord(user, vehicleId, request);
        return ResponseEntity.created(
                URI.create("/api/owner/vehicles/" + vehicleId + "/damage-records/" + response.getId()))
                .body(response);
    }

    @GetMapping("/{vehicleId}/damage-records")
    public List<DamageRecordResponse> listDamageRecords(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId) {
        return vehicleDamageService.listDamageRecords(user, vehicleId);
    }

    @PatchMapping("/{vehicleId}/damage-records/{damageId}")
    public DamageRecordResponse updateDamageStatus(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long vehicleId,
            @PathVariable Long damageId,
            @Valid @RequestBody DamageUpdateRequest request) {
        return vehicleDamageService.updateDamageStatus(user, vehicleId, damageId, request);
    }
}
