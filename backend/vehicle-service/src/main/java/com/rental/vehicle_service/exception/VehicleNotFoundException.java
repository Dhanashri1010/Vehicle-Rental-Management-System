package com.rental.vehicle_service.exception;

public class VehicleNotFoundException extends RuntimeException {
    public VehicleNotFoundException(String message) {
        super(message);
    }
    public VehicleNotFoundException(Long vehicleId) {
        super("Vehicle not found with id " + vehicleId);
    }
}
