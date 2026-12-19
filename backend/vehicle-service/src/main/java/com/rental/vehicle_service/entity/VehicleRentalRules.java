package com.rental.vehicle_service.entity;

import com.rental.vehicle_service.enums.LicenceCategory;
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

@Getter
@Setter
@Entity
@Table(name = "vehicle_rental_rules")
public class VehicleRentalRules extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn( nullable = false, unique = true, updatable = false)
    private Vehicle vehicle;

    // ---------------------------------------------------------------- safety

    @Column(nullable = false)
    private boolean helmetIncluded;


    private Integer helmetCount;

    @Column( nullable = false)
    private boolean roadsideAssistanceAvailable;

    @Column( length = 300)
    private String roadsideAssistanceInfo;

    // ---------------------------------------------------------------- who may rent

    // Information only. Checking a renter's age or licence belongs to the KYC process.

    private Integer minimumRenterAge;

    @Enumerated(EnumType.STRING)
    @Column( length = 40)
    private LicenceCategory requiredLicenceCategory;

    // ---------------------------------------------------------------- rules and instructions

    @Column( length = 500)
    private String geographicRestrictions;

    @Column( length = 500)
    private String pickupReturnConditions;

    @Column( length = 1000)
    private String rentalRestrictions;

    @Column( length = 1000)
    private String ownerInstructions;

    @Column( length = 500)
    private String insuranceNotes;
}