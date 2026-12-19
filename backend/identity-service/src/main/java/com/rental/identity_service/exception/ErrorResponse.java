package com.rental.identity_service.exception;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    private LocalDateTime timestamp;
    private int status;
    private String message;
    private Map<String, String> errors;

    public ErrorResponse() {
    }

    public ErrorResponse(LocalDateTime timestamp, int status,
                         String message, Map<String, String> errors) {
        this.timestamp = timestamp;
        this.status = status;
        this.message = message;
        this.errors = errors;
    }

    public static ErrorResponse of(int status, String message) {
        return new ErrorResponse(
                LocalDateTime.now(),
                status,
                message,
                null
        );
    }

    public static ErrorResponse of(int status, String message,
                                   Map<String, String> errors) {
        return new ErrorResponse(
                LocalDateTime.now(),
                status,
                message,
                errors
        );
    }
}
