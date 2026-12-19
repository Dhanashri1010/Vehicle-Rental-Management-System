package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.MaintenanceStatus;
import com.rental.vehicle_service.enums.MaintenanceType;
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
@Table(name = "vehicle_maintenance_records",
        indexes = @Index(name = "idx_maintenance_vehicle_period", columnList = "vehicle_id, start_time, end_time"))
public class VehicleMaintenance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, updatable = false)
    private Vehicle vehicle;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 30)
    private MaintenanceType maintenanceType;

    @Column( length = 500)
    private String description;

    // The vehicle is unavailable between these two moments (UTC) while the record is active
    @Column( nullable = false)
    private Instant startTime;

    @Column( nullable = false)
    private Instant endTime;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private MaintenanceStatus status = MaintenanceStatus.SCHEDULED;


    private LocalDate nextServiceDate;
}