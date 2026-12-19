package com.rental.vehicle_service.controller;

import com.rental.vehicle_service.dto.request.AdminDecisionRequest;
import com.rental.vehicle_service.dto.response.DocumentResponse;
import com.rental.vehicle_service.dto.response.PageResponse;
import com.rental.vehicle_service.dto.response.StoredFileResource;
import com.rental.vehicle_service.dto.response.VehicleOwnerResponse;
import com.rental.vehicle_service.dto.response.VehicleStatusHistoryResponse;
import com.rental.vehicle_service.dto.response.VehicleSummaryResponse;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.security.AuthenticatedUser;
import com.rental.vehicle_service.service.AdminVehicleService;
import com.rental.vehicle_service.service.VehicleDocumentService;
import com.rental.vehicle_service.service.VehiclePhotoService;
import com.rental.vehicle_service.service.VehicleQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/vehicles")
@RequiredArgsConstructor
public class AdminVehicleController {

    private final AdminVehicleService adminVehicleService;
    private final VehicleQueryService vehicleQueryService;
    private final VehicleDocumentService vehicleDocumentService;
    private final VehiclePhotoService vehiclePhotoService;

    @GetMapping
    public PageResponse<VehicleSummaryResponse> listVehicles(
            @RequestParam(required = false) ListingStatus listingStatus,
            @RequestParam(required = false) VerificationStatus verificationStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return vehicleQueryService.listAdminVehicles(
                listingStatus, verificationStatus, page, size, sortBy, direction);
    }

    @GetMapping("/pending")
    public PageResponse<VehicleSummaryResponse> listPendingVehicles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        return vehicleQueryService.listAdminVehicles(
                null, VerificationStatus.PENDING, page, size, sortBy, direction);
    }

    @GetMapping("/{vehicleId}")
    public VehicleOwnerResponse getVehicleDetails(@PathVariable Long vehicleId) {
        return vehicleQueryService.getAdminVehicle(vehicleId);
    }

    @GetMapping("/{vehicleId}/history")
    public List<VehicleStatusHistoryResponse> getVehicleHistory(@PathVariable Long vehicleId) {
        return vehicleQueryService.getAdminVehicleHistory(vehicleId);
    }

    @PostMapping("/{vehicleId}/approve")
    public VehicleOwnerResponse approveVehicle(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long vehicleId,
            @Valid @RequestBody(required = false) AdminDecisionRequest request) {
        return adminVehicleService.approveVehicle(admin, vehicleId, request);
    }

    @PostMapping("/{vehicleId}/reject")
    public VehicleOwnerResponse rejectVehicle(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long vehicleId,
            @Valid @RequestBody AdminDecisionRequest request) {
        return adminVehicleService.rejectVehicle(admin, vehicleId, request);
    }

    @PostMapping("/{vehicleId}/request-correction")
    public VehicleOwnerResponse requestCorrections(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long vehicleId,
            @Valid @RequestBody AdminDecisionRequest request) {
        return adminVehicleService.requestCorrections(admin, vehicleId, request);
    }

    @PostMapping("/{vehicleId}/suspend")
    public VehicleOwnerResponse suspendVehicle(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long vehicleId,
            @Valid @RequestBody AdminDecisionRequest request) {
        return adminVehicleService.suspendVehicle(admin, vehicleId, request);
    }

    @PostMapping("/{vehicleId}/reactivate")
    public VehicleOwnerResponse reactivateVehicle(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long vehicleId,
            @Valid @RequestBody(required = false) AdminDecisionRequest request) {
        return adminVehicleService.reactivateVehicle(admin, vehicleId, request);
    }

    // ---------------------------------------------------------------- document verification

    @GetMapping("/{vehicleId}/documents")
    public List<DocumentResponse> listVehicleDocuments(@PathVariable Long vehicleId) {
        return vehicleDocumentService.listDocumentsForAdmin(vehicleId);
    }

    @GetMapping("/{vehicleId}/documents/{documentId}/file")
    public ResponseEntity<Resource> downloadVehicleDocument(@PathVariable Long vehicleId,
                                                            @PathVariable Long documentId) {
        StoredFileResource file = vehicleDocumentService.loadDocumentFileForAdmin(vehicleId, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getFileName() + "\"")
                .body(file.getResource());
    }

    @GetMapping("/{vehicleId}/photos/{photoId}/file")
    public ResponseEntity<Resource> viewVehiclePhoto(@PathVariable Long vehicleId,
                                                     @PathVariable Long photoId) {
        StoredFileResource file = vehiclePhotoService.loadAdminPhotoFile(vehicleId, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFileName() + "\"")
                .body(file.getResource());
    }

    @PatchMapping("/{vehicleId}/documents/{documentId}/verify")
    public DocumentResponse verifyDocument(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long vehicleId,
            @PathVariable Long documentId) {
        return vehicleDocumentService.verifyDocument(admin, vehicleId, documentId);
    }

    @PatchMapping("/{vehicleId}/documents/{documentId}/reject")
    public DocumentResponse rejectDocument(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable Long vehicleId,
            @PathVariable Long documentId,
            @Valid @RequestBody AdminDecisionRequest request) {
        return vehicleDocumentService.rejectDocument(admin, vehicleId, documentId, request.getReason());
    }
}
