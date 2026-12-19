package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.VehicleDocument;
import com.rental.vehicle_service.enums.DocumentStatus;
import com.rental.vehicle_service.enums.DocumentType;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

// Describes a document. It never contains the file itself or its storage location.
@Getter
@Setter
public class DocumentResponse {

    private Long id;
    private DocumentType documentType;
    private String documentNumber;
    private String issuerName;
    private String holderName;
    private LocalDate expiryDate;
    private boolean expired;
    private DocumentStatus status;
    private String rejectionReason;
    private String originalFileName;
    private String contentType;
    private Long sizeBytes;
    private Instant uploadedAt;

    public static DocumentResponse from(VehicleDocument document) {
        DocumentResponse response = new DocumentResponse();
        response.setId(document.getId());
        response.setDocumentType(document.getDocumentType());
        response.setDocumentNumber(document.getDocumentNumber());
        response.setIssuerName(document.getIssuerName());
        response.setHolderName(document.getHolderName());
        response.setExpiryDate(document.getExpiryDate());
        response.setExpired(document.getExpiryDate() != null && document.getExpiryDate().isBefore(LocalDate.now()));
        response.setStatus(document.getStatus());
        response.setRejectionReason(document.getRejectionReason());
        response.setOriginalFileName(document.getOriginalFileName());
        response.setContentType(document.getContentType());
        response.setSizeBytes(document.getSizeBytes());
        response.setUploadedAt(document.getCreatedAt());
        return response;
    }
}