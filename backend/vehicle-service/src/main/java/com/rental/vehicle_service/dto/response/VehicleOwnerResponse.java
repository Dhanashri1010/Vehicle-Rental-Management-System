package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.EvSpecification;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleAccessory;
import com.rental.vehicle_service.entity.VehicleDocument;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.entity.VehicleProgram;
import com.rental.vehicle_service.entity.VehicleRentalRules;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
public class VehicleOwnerResponse extends VehicleBaseResponse {

    private String registrationNumber;
    private String pickupAddress;

    private VerificationStatus verificationStatus;
    private ListingStatus listingStatus;
    private String rejectionReason;

    private List<DocumentResponse> documents;

    private Instant createdAt;
    private Instant updatedAt;

    public static VehicleOwnerResponse from(Vehicle vehicle,
                                            VehiclePricing pricing,
                                            VehicleProgram program,
                                            VehicleRentalRules rules,
                                            EvSpecification ev,
                                            List<VehicleAccessory> accessories,
                                            List<VehiclePhoto> photos,
                                            List<VehicleDocument> documents) {
        VehicleOwnerResponse response = new VehicleOwnerResponse();
        fillCommonFields(response, vehicle, pricing, program, rules, ev, accessories, photos, true);

        response.setRegistrationNumber(vehicle.getRegistrationNumber());
        response.setPickupAddress(vehicle.getPickupAddress());
        response.setVerificationStatus(vehicle.getVerificationStatus());
        response.setListingStatus(vehicle.getListingStatus());
        response.setRejectionReason(vehicle.getRejectionReason());

        List<VehicleDocument> safeDocuments = documents == null ? List.of() : documents;
        response.setDocuments(safeDocuments.stream()
                .map(DocumentResponse::from)
                .toList());

        response.setCreatedAt(vehicle.getCreatedAt());
        response.setUpdatedAt(vehicle.getUpdatedAt());
        return response;
    }
}
