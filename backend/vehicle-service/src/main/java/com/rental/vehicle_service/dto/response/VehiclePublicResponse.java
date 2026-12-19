package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.EvSpecification;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleAccessory;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.entity.VehicleProgram;
import com.rental.vehicle_service.entity.VehicleRentalRules;
import com.rental.vehicle_service.enums.VerificationStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Getter
@Setter
public class VehiclePublicResponse extends VehicleBaseResponse {

    // True only when an admin has approved the vehicle after reviewing its documents
    private boolean verifiedBadge;

    public static VehiclePublicResponse from(Vehicle vehicle,
                                             VehiclePricing pricing,
                                             VehicleProgram program,
                                             VehicleRentalRules rules,
                                             EvSpecification ev,
                                             List<VehicleAccessory> accessories,
                                             List<VehiclePhoto> photos) {
        VehiclePublicResponse response = new VehiclePublicResponse();
        fillCommonFields(response, vehicle, pricing, program, rules, ev, accessories, photos, false);

        // Round coordinates to 2 decimal places (~1 km) so exact pickup location stays private
        response.setLatitude(roundCoordinate(vehicle.getLatitude()));
        response.setLongitude(roundCoordinate(vehicle.getLongitude()));
        response.setVerifiedBadge(vehicle.getVerificationStatus() == VerificationStatus.APPROVED);
        return response;
    }

    private static BigDecimal roundCoordinate(BigDecimal coordinate) {
        return coordinate == null ? null : coordinate.setScale(2, RoundingMode.HALF_UP);
    }
}
