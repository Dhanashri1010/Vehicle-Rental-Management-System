package com.rental.identity_service.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OtpSendRequest {

    @NotBlank(message = "Email or mobile number is required")
    private String identifier;
}