package com.rental.order_service.exception;

import org.springframework.http.HttpStatus;

public class InvalidRentalPeriodException extends ApiException {
    public InvalidRentalPeriodException(String message) { super(HttpStatus.BAD_REQUEST, message); }
}
