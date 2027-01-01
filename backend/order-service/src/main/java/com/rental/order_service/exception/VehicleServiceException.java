package com.rental.order_service.exception;

import org.springframework.http.HttpStatus;

public class VehicleServiceException extends ApiException {
    public VehicleServiceException(String message) { super(HttpStatus.SERVICE_UNAVAILABLE, message); }
}
