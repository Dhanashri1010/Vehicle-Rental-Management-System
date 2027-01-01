package com.rental.order_service.exception;

import org.springframework.http.HttpStatus;

public class VehicleNotAvailableException extends ApiException {
    public VehicleNotAvailableException(String message) { super(HttpStatus.CONFLICT, message); }
}
