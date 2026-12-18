package com.rental.identity_service.dto;

import com.rental.identity_service.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateStatusRequest {

    @NotNull(message = "Account status is required")
    private AccountStatus accountStatus;
}