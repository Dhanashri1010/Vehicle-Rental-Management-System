package com.rental.vehicle_service.entity;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.PurposeTag;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.enums.VerificationStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(
        name = "vehicles",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_vehicle_registration_number", columnNames = "registration_number")
        },
        indexes = {
                @Index(name = "idx_vehicle_owner_listing", columnList = "owner_id, listing_status"),
                @Index(name = "idx_vehicle_city_category", columnList = "city, category"),
                @Index(name = "idx_vehicle_status", columnList = "verification_status, listing_status"),
                @Index(name = "idx_vehicle_geo", columnList = "latitude, longitude")
        })
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The user id from Identity Service. It is a plain number, not a database link.
    @Column(nullable = false, updatable = false)
    private Long ownerId;

    // ---------------------------------------------------------------- basic details

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private VehicleCategory category;

    @Column(nullable = false, length = 60)
    private String brand;

    @Column( nullable = false, length = 60)
    private String model;

    @Column( length = 60)
    private String variant;

    @Column( nullable = false)
    private Integer manufacturingYear;

    // Stored in upper case without spaces or dashes, for example MH12AB1234 (the service does this).
    @Column( nullable = false, length = 20)
    private String registrationNumber;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private FuelType fuelType;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private TransmissionType transmission;

    // Not used for electric vehicles

    private Integer engineCapacityCc;

    @Column( nullable = false)
    private Integer seatingCapacity;

    @Column(nullable = false, length = 40)
    private String colour;

    // Fuel vehicles only. For electric vehicles the range is in the EV specification.
    @Column( precision = 5, scale = 2)
    private BigDecimal mileageKmpl;

    @Column( length = 2000)
    private String description;

    // ---------------------------------------------------------------- location

    @Column( nullable = false, length = 60)
    private String city;

    @Column( nullable = false, length = 80)
    private String area;

    @Column( precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column( precision = 9, scale = 6)
    private BigDecimal longitude;

    // The exact address. It is private and must never appear in public responses.
    @Column( nullable = false, length = 300)
    private String pickupAddress;

    // ---------------------------------------------------------------- status

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 30)
    private VerificationStatus verificationStatus = VerificationStatus.NOT_SUBMITTED;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 30)
    private ListingStatus listingStatus = ListingStatus.DRAFT;

    @Column( length = 500)
    private String rejectionReason;

    @Column( length = 500)
    private String adminRemarks;


    private Long verifiedByAdminId;


    private Instant verifiedAt;

    // ---------------------------------------------------------------- environmental data

    // Left empty unless the owner provides a reliable figure. We never invent a value.

    private Integer declaredCo2GramsPerKm;

    @Column( length = 200)
    private String emissionDataSource;

    // ---------------------------------------------------------------- tags

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable( joinColumns = @JoinColumn(name = "vehicle_id"))
    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 30)
    @BatchSize(size = 50)
    private Set<PurposeTag> purposes = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "vehicle_features", joinColumns = @JoinColumn(name = "vehicle_id"))
    @Column(name = "feature", nullable = false, length = 60)
    @BatchSize(size = 50)
    private Set<String> features = new HashSet<>();

    // ---------------------------------------------------------------- housekeeping

    // Prevents two people from silently overwriting each other's changes
    @Version
    @Column( nullable = false)
    private Long version;

    @Column( nullable = false, updatable = false)
    private Instant createdAt;

    @Column( nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}