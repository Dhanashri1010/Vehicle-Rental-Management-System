package com.rental.order_service.exception;

import org.springframework.http.HttpStatus;

public class InvalidSessionException extends ApiException {
    public InvalidSessionException(String message) { super(HttpStatus.UNAUTHORIZED, message); }
}
