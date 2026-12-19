package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.VehicleStatusHistory;
import com.rental.vehicle_service.enums.ActorRole;
import com.rental.vehicle_service.enums.HistoryEventType;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.enums.VerificationStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class VehicleStatusHistoryResponse {

    private Long id;
    private HistoryEventType eventType;
    private Long actorUserId;
    private ActorRole actorRole;
    private VerificationStatus fromVerificationStatus;
    private VerificationStatus toVerificationStatus;
    private ListingStatus fromListingStatus;
    private ListingStatus toListingStatus;
    private String remarks;
    private Instant createdAt;

    public static VehicleStatusHistoryResponse from(VehicleStatusHistory history) {
        VehicleStatusHistoryResponse response = new VehicleStatusHistoryResponse();
        response.setId(history.getId());
        response.setEventType(history.getEventType());
        response.setActorUserId(history.getActorUserId());
        response.setActorRole(history.getActorRole());
        response.setFromVerificationStatus(history.getFromVerificationStatus());
        response.setToVerificationStatus(history.getToVerificationStatus());
        response.setFromListingStatus(history.getFromListingStatus());
        response.setToListingStatus(history.getToListingStatus());
        response.setRemarks(history.getRemarks());
        response.setCreatedAt(history.getCreatedAt());
        return response;
    }
}
