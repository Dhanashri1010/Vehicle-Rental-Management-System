package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.CancellationPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "vehicle_pricing")
public class VehiclePricing extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, unique = true, updatable = false)
    private Vehicle vehicle;

    // Rental prices in rupees. An empty value means the owner does not offer that plan.
    @Column( precision = 10, scale = 2)
    private BigDecimal hourlyPrice;

    @Column( precision = 10, scale = 2)
    private BigDecimal dailyPrice;

    @Column( precision = 10, scale = 2)
    private BigDecimal weeklyPrice;

    @Column( precision = 10, scale = 2)
    private BigDecimal monthlyPrice;

    // Refundable deposit. Collecting and refunding it belongs to Payment Service.
    @Column( nullable = false, precision = 10, scale = 2)
    private BigDecimal securityDeposit = BigDecimal.ZERO;

    // Included kilometres per day (decision D5). An empty value means no kilometre limit.

    private Integer includedKmPerDay;

    // Charge for each kilometre above the included limit
    @Column( precision = 8, scale = 2)
    private BigDecimal extraKmCharge;

    // Charge for each hour of late return
    @Column( precision = 10, scale = 2)
    private BigDecimal lateReturnChargePerHour;

    // Optional insurance charge per rental day, if the owner charges for it
    @Column( precision = 10, scale = 2)
    private BigDecimal insuranceChargePerDay;

    @Column( nullable = false)
    private Integer minRentalHours = 1;

    // An empty value means there is no maximum duration

    private Integer maxRentalHours;

    @Column( nullable = false)
    private boolean deliveryAvailable;

    @Column( precision = 10, scale = 2)
    private BigDecimal deliveryCharge;

    @Enumerated(EnumType.STRING)
    @Column( nullable = false, length = 20)
    private CancellationPolicy cancellationPolicy = CancellationPolicy.MODERATE;

    @Column( length = 500)
    private String cancellationInstructions;
}