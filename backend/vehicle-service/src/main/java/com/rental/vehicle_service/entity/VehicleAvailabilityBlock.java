package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.BlockReason;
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
@Table(name = "vehicle_availability_blocks",
        indexes = @Index(name = "idx_block_vehicle_period", columnList = "vehicle_id, start_time, end_time"))
public class VehicleAvailabilityBlock extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, updatable = false)
    private Vehicle vehicle;

    // The owner is unavailable from this moment (UTC) ...
    @Column( nullable = false)
    private Instant startTime;

    // ... until this moment (UTC)
    @Column( nullable = false)
    private Instant endTime;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private BlockReason reason;

    @Column( length = 300)
    private String note;
}