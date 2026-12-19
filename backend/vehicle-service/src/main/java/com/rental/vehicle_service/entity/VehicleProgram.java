package com.rental.vehicle_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "vehicle_programs")
public class VehicleProgram extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false, unique = true, updatable = false)
    private Vehicle vehicle;

    // ---------------------------------------------------------------- delivery riders and commercial use

    @Column(name = "delivery_rider_eligible", nullable = false)
    private boolean deliveryRiderEligible;

    @Column(name = "commercial_use_allowed", nullable = false)
    private boolean commercialUseAllowed;

    @Column(name = "usage_restrictions", length = 500)
    private String usageRestrictions;

    // ---------------------------------------------------------------- upgrades

    @Column(name = "upgrade_eligible", nullable = false)
    private boolean upgradeEligible;
}
