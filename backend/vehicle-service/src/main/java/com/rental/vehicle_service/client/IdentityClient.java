package com.rental.vehicle_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "identity-service", url = "${app.identity.base-url}")
public interface IdentityClient {

    // Identity accepts this call only if the token is valid, the account is ACTIVE
    // and the token version is current.
    @GetMapping("/api/users/me")
    IdentityUserResponse getCurrentUser(@RequestHeader("Authorization") String authorization);
}