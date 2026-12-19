package com.rental.vehicle_service.exception;

public class UnauthorizedVehicleAccessException extends RuntimeException {
    public UnauthorizedVehicleAccessException(String message) {
        super(message);
    }
}
