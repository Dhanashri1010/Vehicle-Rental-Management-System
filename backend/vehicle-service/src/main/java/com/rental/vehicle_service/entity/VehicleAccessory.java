package com.rental.vehicle_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "vehicle_accessories",
        indexes = @Index(name = "idx_accessory_vehicle", columnList = "vehicle_id"))
public class VehicleAccessory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, updatable = false)
    private Vehicle vehicle;

    // For example: phone holder, luggage box, rain cover
    @Column( nullable = false, length = 100)
    private String name;

    // True when the accessory comes with the rental at no extra cost
    @Column( nullable = false)
    private boolean includedFree = true;

    // Charge for a paid accessory, in rupees
    @Column( precision = 10, scale = 2)
    private BigDecimal extraCharge;
}