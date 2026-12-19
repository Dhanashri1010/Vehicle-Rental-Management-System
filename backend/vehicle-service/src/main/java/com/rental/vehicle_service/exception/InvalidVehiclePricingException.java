package com.rental.vehicle_service.exception;

public class InvalidVehiclePricingException extends RuntimeException {
    public InvalidVehiclePricingException(String message) {
        super(message);
    }
}
