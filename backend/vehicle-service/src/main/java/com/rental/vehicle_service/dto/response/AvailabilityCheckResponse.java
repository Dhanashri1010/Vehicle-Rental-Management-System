package com.rental.vehicle_service.dto.response;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class AvailabilityCheckResponse {

    private Long vehicleId;
    private Instant startTime;
    private Instant endTime;
    private boolean available;
    private String reason;

    public AvailabilityCheckResponse() {
    }

    public AvailabilityCheckResponse(Long vehicleId, Instant startTime, Instant endTime,
                                     boolean available, String reason) {
        this.vehicleId = vehicleId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.available = available;
        this.reason = reason;
    }
}
