package com.rental.vehicle_service.dto.request;

import com.rental.vehicle_service.enums.BlockReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class AvailabilityBlockRequest {

    @NotNull(message = "Start time is required")
    private Instant startTime;

    @NotNull(message = "End time is required")
    private Instant endTime;

    @NotNull(message = "Block reason is required")
    private BlockReason reason;

    @Size(max = 300, message = "Note must be at most 300 characters")
    private String note;
}
