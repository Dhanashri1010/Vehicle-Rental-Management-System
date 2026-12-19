package com.rental.vehicle_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

// Only the three fields we need from Identity's reply. Everything else is ignored.
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class IdentityUserResponse {

    private Long id;
    private Set<String> roles;
    private String accountStatus;
}