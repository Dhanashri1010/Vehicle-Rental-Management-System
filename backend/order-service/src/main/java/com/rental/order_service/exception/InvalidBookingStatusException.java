package com.rental.order_service.exception;

import org.springframework.http.HttpStatus;

public class InvalidBookingStatusException extends ApiException {
    public InvalidBookingStatusException(String message) { super(HttpStatus.CONFLICT, message); }
}
