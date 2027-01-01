package com.rental.order_service.dto;

import lombok.*;
import java.time.Instant;
import java.util.Map;

@Getter @AllArgsConstructor
public class ErrorResponse {
    private final Instant timestamp;
    private final int status;
    private final String message;
    private final Map<String, String> validationErrors;
}
