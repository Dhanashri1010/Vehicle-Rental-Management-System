package com.rental.order_service.exception;

import org.springframework.http.HttpStatus;

public class IdentityServiceException extends ApiException {
    public IdentityServiceException(String message) { super(HttpStatus.SERVICE_UNAVAILABLE, message); }
}
