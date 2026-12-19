package com.rental.identity_service.dto;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateProfileRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Full name must be 2 to 100 characters")
    @Pattern(
            regexp = "^\\p{L}+(?:\\s+\\p{L}+)*$",
            message = "Full name can contain only letters and spaces"
    )
    private String fullName;
}
