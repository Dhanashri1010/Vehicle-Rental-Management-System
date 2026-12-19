package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.enums.VerificationStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class VehicleSummaryResponse {

    private Long id;
    private String name;
    private VehicleCategory category;
    private String brand;
    private String model;
    private Integer manufacturingYear;
    private String registrationNumber;
    private String city;
    private String area;
    private VerificationStatus verificationStatus;
    private ListingStatus listingStatus;
    private Instant createdAt;
    private Instant updatedAt;

    public static VehicleSummaryResponse from(Vehicle vehicle) {
        VehicleSummaryResponse response = new VehicleSummaryResponse();
        response.setId(vehicle.getId());
        response.setName(vehicle.getName());
        response.setCategory(vehicle.getCategory());
        response.setBrand(vehicle.getBrand());
        response.setModel(vehicle.getModel());
        response.setManufacturingYear(vehicle.getManufacturingYear());
        response.setRegistrationNumber(vehicle.getRegistrationNumber());
        response.setCity(vehicle.getCity());
        response.setArea(vehicle.getArea());
        response.setVerificationStatus(vehicle.getVerificationStatus());
        response.setListingStatus(vehicle.getListingStatus());
        response.setCreatedAt(vehicle.getCreatedAt());
        response.setUpdatedAt(vehicle.getUpdatedAt());
        return response;
    }
}