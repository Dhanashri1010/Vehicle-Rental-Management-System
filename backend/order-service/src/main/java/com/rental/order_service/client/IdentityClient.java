package com.rental.order_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "identity-service", url = "${app.identity.base-url}")
public interface IdentityClient {
    @GetMapping("/api/users/me")
    IdentityUserResponse getCurrentUser(@RequestHeader("Authorization") String authorization);
}
