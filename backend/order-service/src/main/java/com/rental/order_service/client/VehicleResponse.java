package com.rental.order_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import java.math.BigDecimal;
import java.util.Set;

/** Must match the other service's JSON. */
@Getter @Setter @JsonIgnoreProperties(ignoreUnknown = true)
public class VehicleResponse {
    private Long id;
    private String name;
    private VehiclePricing pricing;
}
