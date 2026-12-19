package com.rental.vehicle_service.dto.request;

import com.rental.vehicle_service.dto.PricingDto;
import jakarta.validation.Valid;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateVehicleRequest extends VehicleRequest {

    // Optional while the listing is a draft. It is required before submitting for verification.
    @Valid
    private PricingDto pricing;
}