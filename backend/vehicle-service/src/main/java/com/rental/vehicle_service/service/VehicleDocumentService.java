package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.response.DocumentResponse;
import com.rental.vehicle_service.dto.response.StoredFileResource;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleDocument;
import com.rental.vehicle_service.enums.DocumentStatus;
import com.rental.vehicle_service.enums.DocumentType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
import com.rental.vehicle_service.exception.InvalidVehicleDataException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.ResourceNotFoundException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.VehicleDocumentRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VehicleDocumentService {

    private static final long MAX_DOCUMENT_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("application/pdf", "image/jpeg", "image/jpg", "image/png");

    private final VehicleRepository vehicleRepository;
    private final VehicleDocumentRepository vehicleDocumentRepository;
    private final FileStorageService fileStorageService;
    private final IdentityVerificationService identityVerificationService;

    @Transactional
    public DocumentResponse uploadDocument(AuthenticatedUser user,
                                           Long vehicleId,
                                           MultipartFile file,
                                           DocumentType documentType,
                                           String documentNumber,
                                           String issuerName,
                                           String holderName,
                                           LocalDate expiryDate) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Documents cannot be added to an archived vehicle");
        }
        if (vehicle.getVerificationStatus() == VerificationStatus.PENDING) {
            throw new InvalidVehicleStatusException(
                    "Documents cannot be uploaded while the vehicle is under review");
        }
        if (documentType == null) {
            throw new InvalidVehicleDataException("Document type is required");
        }

        validateDocumentFile(file);

        String storageKey = fileStorageService.store("documents/vehicle-" + vehicleId, file);

        VehicleDocument document = new VehicleDocument();
        document.setVehicle(vehicle);
        document.setDocumentType(documentType);
        document.setDocumentNumber(trimToNull(documentNumber));
        document.setIssuerName(trimToNull(issuerName));
        document.setHolderName(trimToNull(holderName));
        document.setExpiryDate(expiryDate);
        document.setStorageKey(storageKey);
        document.setOriginalFileName(cleanFileName(file.getOriginalFilename()));
        document.setContentType(normalizeContentType(file.getContentType()));
        document.setSizeBytes(file.getSize());
        document.setStatus(DocumentStatus.PENDING);

        return DocumentResponse.from(vehicleDocumentRepository.save(document));
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listOwnerDocuments(AuthenticatedUser user, Long vehicleId) {
        findOwnedVehicle(user, vehicleId);
        return toResponses(vehicleDocumentRepository.findByVehicleId(vehicleId));
    }

    @Transactional(readOnly = true)
    public StoredFileResource loadOwnerDocumentFile(AuthenticatedUser user, Long vehicleId, Long documentId) {
        findOwnedVehicle(user, vehicleId);
        return loadDocumentResource(vehicleId, documentId);
    }

    @Transactional
    public void deleteDocument(AuthenticatedUser user, Long vehicleId, Long documentId) {
        identityVerificationService.requireRole(user, "OWNER");
        Vehicle vehicle = findOwnedVehicle(user, vehicleId);

        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("Documents cannot be deleted from an archived vehicle");
        }
        if (vehicle.getVerificationStatus() == VerificationStatus.PENDING) {
            throw new InvalidVehicleStatusException(
                    "Documents cannot be deleted while the vehicle is under review");
        }

        VehicleDocument document = vehicleDocumentRepository.findByIdAndVehicleId(documentId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id " + documentId));

        if (document.getStatus() == DocumentStatus.VERIFIED
                && vehicle.getVerificationStatus() == VerificationStatus.APPROVED) {
            throw new InvalidVehicleStatusException(
                    "A verified document on an approved vehicle cannot be deleted directly");
        }

        String storageKey = document.getStorageKey();
        vehicleDocumentRepository.delete(document);
        fileStorageService.deleteQuietly(storageKey);
    }

    // ---------------------------------------------------------------- admin document operations

    @Transactional(readOnly = true)
    public List<DocumentResponse> listDocumentsForAdmin(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new VehicleNotFoundException(vehicleId);
        }
        return toResponses(vehicleDocumentRepository.findByVehicleId(vehicleId));
    }

    private List<DocumentResponse> toResponses(List<VehicleDocument> documents) {
        return documents.stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public StoredFileResource loadDocumentFileForAdmin(Long vehicleId, Long documentId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new VehicleNotFoundException(vehicleId);
        }
        return loadDocumentResource(vehicleId, documentId);
    }

    @Transactional
    public DocumentResponse verifyDocument(AuthenticatedUser admin, Long vehicleId, Long documentId) {
        identityVerificationService.requireRole(admin, "ADMIN");
        VehicleDocument document = findDocument(vehicleId, documentId);

        if (document.getExpiryDate() != null && document.getExpiryDate().isBefore(LocalDate.now())) {
            throw new InvalidVehicleStatusException("An expired document cannot be verified");
        }

        document.setStatus(DocumentStatus.VERIFIED);
        document.setRejectionReason(null);
        document.setReviewedByAdminId(admin.getUserId());
        document.setReviewedAt(Instant.now());

        return DocumentResponse.from(vehicleDocumentRepository.save(document));
    }

    @Transactional
    public DocumentResponse rejectDocument(AuthenticatedUser admin, Long vehicleId, Long documentId, String reason) {
        identityVerificationService.requireRole(admin, "ADMIN");
        VehicleDocument document = findDocument(vehicleId, documentId);

        if (reason == null || reason.isBlank()) {
            throw new InvalidVehicleDataException("Rejection reason is required");
        }

        document.setStatus(DocumentStatus.REJECTED);
        document.setRejectionReason(reason.trim());
        document.setReviewedByAdminId(admin.getUserId());
        document.setReviewedAt(Instant.now());

        return DocumentResponse.from(vehicleDocumentRepository.save(document));
    }

    private Vehicle findOwnedVehicle(AuthenticatedUser user, Long vehicleId) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));
        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }
        return vehicle;
    }

    private VehicleDocument findDocument(Long vehicleId, Long documentId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            throw new VehicleNotFoundException(vehicleId);
        }
        return vehicleDocumentRepository.findByIdAndVehicleId(documentId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id " + documentId));
    }

    private StoredFileResource loadDocumentResource(Long vehicleId, Long documentId) {
        VehicleDocument document = vehicleDocumentRepository.findByIdAndVehicleId(documentId, vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id " + documentId));
        Resource resource = fileStorageService.loadAsResource(document.getStorageKey());
        return new StoredFileResource(resource, document.getContentType(), document.getOriginalFileName());
    }

    private void validateDocumentFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidVehicleDataException("Document file is required");
        }
        if (file.getSize() > MAX_DOCUMENT_BYTES) {
            throw new InvalidVehicleDataException("Document size cannot exceed 10 MB");
        }
        String contentType = normalizeContentType(file.getContentType());
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new InvalidVehicleDataException("Only PDF, JPEG and PNG documents are allowed");
        }
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        String normalized = contentType.trim().toLowerCase(Locale.ROOT);
        return "image/jpg".equals(normalized) ? "image/jpeg" : normalized;
    }

    private String cleanFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "document.pdf";
        }
        return originalName.replaceAll("[^A-Za-z0-9._-]", "_");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
