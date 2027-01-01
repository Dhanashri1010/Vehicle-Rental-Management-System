package com.rental.order_service.dto;

import com.rental.order_service.enums.RentalType;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.Instant;

@Getter @Setter
public class CreateBookingRequest {
    @NotNull @Positive private Long vehicleId;
    @NotNull private RentalType rentalType;
    @NotNull @Future private Instant startTime;
    @NotNull @Future private Instant endTime;
}
