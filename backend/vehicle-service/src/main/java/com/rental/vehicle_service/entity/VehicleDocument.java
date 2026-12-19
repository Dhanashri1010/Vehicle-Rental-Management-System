package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.DocumentStatus;
import com.rental.vehicle_service.enums.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "vehicle_documents",
        indexes = @Index(name = "idx_document_vehicle_type", columnList = "vehicle_id, document_type"))
public class VehicleDocument extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, updatable = false)
    private Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 30, updatable = false)
    private DocumentType documentType;

    // The RC number, the insurance policy number, the certificate number, and so on
    @Column(length = 60)
    private String documentNumber;

    // The RTO, the insurance company, or the testing centre
    @Column(length = 120)
    private String issuerName;

    // The name written on the document
    @Column( length = 120)
    private String holderName;


    private LocalDate expiryDate;

    // ---------------------------------------------------------------- the stored file

    @Column( nullable = false, unique = true, length = 300)
    private String storageKey;

    @Column( length = 255)
    private String originalFileName;

    @Column( nullable = false, length = 100)
    private String contentType;

    @Column( nullable = false)
    private Long sizeBytes;

    // ---------------------------------------------------------------- admin review

    // PENDING means uploaded but not reviewed. VERIFIED is set only by an admin.
    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private DocumentStatus status = DocumentStatus.PENDING;

    @Column( length = 500)
    private String rejectionReason;

    private Long reviewedByAdminId;


    private Instant reviewedAt;
}