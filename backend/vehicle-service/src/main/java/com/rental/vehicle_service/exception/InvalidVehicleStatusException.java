package com.rental.vehicle_service.exception;

public class InvalidVehicleStatusException extends RuntimeException {
    public InvalidVehicleStatusException(String message) {
        super(message);
    }
}
