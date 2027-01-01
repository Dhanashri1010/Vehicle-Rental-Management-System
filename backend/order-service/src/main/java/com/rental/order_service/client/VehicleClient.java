package com.rental.order_service.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "vehicle-service", url = "${app.vehicle.base-url}")
public interface VehicleClient {
    @GetMapping("/api/vehicles/{id}")
    VehicleResponse getVehicle(@PathVariable("id") Long id);

    @GetMapping("/api/vehicles/{id}/availability")
    AvailabilityResponse checkAvailability(@PathVariable("id") Long id,
            @RequestParam("startTime") String startTime, @RequestParam("endTime") String endTime);
}
