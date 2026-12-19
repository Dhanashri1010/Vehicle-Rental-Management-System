package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.ActorRole;
import com.rental.vehicle_service.enums.HistoryEventType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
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

// Each row is written once and never changed, so it works as an audit trail.
@Getter
@Setter
@Entity
@Table(name = "vehicle_status_history",
        indexes = @Index(name = "idx_history_vehicle_time", columnList = "vehicle_id, created_at"))
public class VehicleStatusHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, updatable = false)
    private Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 30, updatable = false)
    private HistoryEventType eventType;

    // The user who caused the change (from the login token)
    @Column( nullable = false, updatable = false)
    private Long actorUserId;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20, updatable = false)
    private ActorRole actorRole;

    @Enumerated(EnumType.STRING)
    @Column( length = 30, updatable = false)
    private VerificationStatus fromVerificationStatus;

    @Enumerated(EnumType.STRING)
    @Column( length = 30, updatable = false)
    private VerificationStatus toVerificationStatus;

    @Enumerated(EnumType.STRING)
    @Column( length = 30, updatable = false)
    private ListingStatus fromListingStatus;

    @Enumerated(EnumType.STRING)
    @Column( length = 30, updatable = false)
    private ListingStatus toListingStatus;

    @Column( length = 500, updatable = false)
    private String remarks;
}