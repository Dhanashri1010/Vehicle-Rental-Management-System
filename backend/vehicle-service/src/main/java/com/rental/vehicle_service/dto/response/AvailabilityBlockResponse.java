package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.VehicleAvailabilityBlock;
import com.rental.vehicle_service.enums.BlockReason;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class AvailabilityBlockResponse {

    private Long id;
    private Instant startTime;
    private Instant endTime;
    private BlockReason reason;
    private String note;
    private Instant createdAt;

    public static AvailabilityBlockResponse from(VehicleAvailabilityBlock block) {
        AvailabilityBlockResponse response = new AvailabilityBlockResponse();
        response.setId(block.getId());
        response.setStartTime(block.getStartTime());
        response.setEndTime(block.getEndTime());
        response.setReason(block.getReason());
        response.setNote(block.getNote());
        response.setCreatedAt(block.getCreatedAt());
        return response;
    }
}
