package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.DamageSeverity;
import com.rental.vehicle_service.enums.DamageStatus;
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

@Getter
@Setter
@Entity
@Table(name = "vehicle_damage_records",
        indexes = @Index(name = "idx_damage_vehicle_status", columnList = "vehicle_id, status"))
public class VehicleDamageRecord extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, updatable = false)
    private Vehicle vehicle;

    @Column( nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private DamageSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private DamageStatus status = DamageStatus.OPEN;

    // The user who recorded it (from the login token)
    @Column( nullable = false, updatable = false)
    private Long recordedByUserId;

    // Stays empty until Booking Service exists. We never invent a rental reference.
    @Column( updatable = false)
    private Long bookingId;

    @Column( length = 500)
    private String repairNotes;


    private Instant repairedAt;
}