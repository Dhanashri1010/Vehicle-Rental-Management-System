package com.rental.identity_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleRequest {

    @NotBlank(message = "Role is required")
    @Pattern(
            regexp = "^(RENTER|OWNER)$",
            message = "Role must be RENTER or OWNER"
    )
    private String role;
}