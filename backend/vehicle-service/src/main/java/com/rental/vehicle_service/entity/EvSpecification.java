package com.rental.vehicle_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "ev_specifications")
public class EvSpecification extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, unique = true, updatable = false)
    private Vehicle vehicle;

    @Column(precision = 6, scale = 2)
    private BigDecimal batteryCapacityKwh;

    // Declared by the owner. This is not live battery data.

    private Integer batteryHealthPercent;

    private Integer estimatedRangeKm;

    // Hours for a full charge
    @Column( precision = 4, scale = 1)
    private BigDecimal chargingTimeHours;

    @Column(length = 40)
    private String chargingConnectorType;

    @Column( length = 300)
    private String chargingRequirements;


    private Integer energyConsumptionWhPerKm;
}