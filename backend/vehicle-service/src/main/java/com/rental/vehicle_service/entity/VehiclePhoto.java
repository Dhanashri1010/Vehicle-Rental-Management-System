package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.PhotoType;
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

@Getter
@Setter
@Entity
@Table(name = "vehicle_photos",
        indexes = @Index(name = "idx_photo_vehicle", columnList = "vehicle_id"))
public class VehiclePhoto extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, updatable = false)
    private Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private PhotoType photoType;

    // The private location of the file inside the storage folder (a generated name)
    @Column( nullable = false, unique = true, length = 300, updatable = false)
    private String storageKey;

    // The name the user's file had. Used only for display, never to build a file path.
    @Column( length = 255)
    private String originalFileName;

    @Column( nullable = false, length = 100)
    private String contentType;

    @Column( nullable = false)
    private Long sizeBytes;

    @Column( nullable = false)
    private boolean primaryPhoto;

    @Column( nullable = false)
    private int sortOrder;

    // Set only for DAMAGE photos
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "damage_record_id")
    private VehicleDamageRecord damageRecord;
}