package com.rental.order_service.exception;

import org.springframework.http.HttpStatus;

public class BookingCancellationException extends ApiException {
    public BookingCancellationException(String message) { super(HttpStatus.CONFLICT, message); }
}
