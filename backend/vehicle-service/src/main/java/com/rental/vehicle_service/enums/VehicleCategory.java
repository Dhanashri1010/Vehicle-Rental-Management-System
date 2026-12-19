package com.rental.vehicle_service.enums;


public enum VehicleCategory {
    BIKE,
    SCOOTER,
    MOTORCYCLE,
    CAR,
    ELECTRIC_BIKE,
    ELECTRIC_SCOOTER,
    ELECTRIC_CAR,
    OTHER;

    public boolean isElectric() {
        return this == ELECTRIC_BIKE || this == ELECTRIC_SCOOTER || this == ELECTRIC_CAR;
    }
}