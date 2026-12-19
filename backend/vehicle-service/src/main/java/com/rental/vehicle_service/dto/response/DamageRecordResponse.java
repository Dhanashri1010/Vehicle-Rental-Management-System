package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.VehicleDamageRecord;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.enums.DamageSeverity;
import com.rental.vehicle_service.enums.DamageStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class DamageRecordResponse {

    private Long id;
    private String description;
    private DamageSeverity severity;
    private DamageStatus status;
    private Long recordedByUserId;
    private Long bookingId;
    private String repairNotes;
    private Instant repairedAt;
    private List<PhotoResponse> photos;
    private Instant createdAt;
    private Instant updatedAt;

    public static DamageRecordResponse from(VehicleDamageRecord record, List<VehiclePhoto> damagePhotos) {
        DamageRecordResponse response = new DamageRecordResponse();
        response.setId(record.getId());
        response.setDescription(record.getDescription());
        response.setSeverity(record.getSeverity());
        response.setStatus(record.getStatus());
        response.setRecordedByUserId(record.getRecordedByUserId());
        response.setBookingId(record.getBookingId());
        response.setRepairNotes(record.getRepairNotes());
        response.setRepairedAt(record.getRepairedAt());

        Long vehicleId = record.getVehicle().getId();
        List<PhotoResponse> photoDtos = new ArrayList<>();
        if (damagePhotos != null) {
            for (VehiclePhoto photo : damagePhotos) {
                PhotoResponse dto = PhotoResponse.from(vehicleId, photo);
                dto.setUrl("/api/owner/vehicles/" + vehicleId + "/photos/" + photo.getId() + "/file");
                photoDtos.add(dto);
            }
        }
        response.setPhotos(photoDtos);

        response.setCreatedAt(record.getCreatedAt());
        response.setUpdatedAt(record.getUpdatedAt());
        return response;
    }
}
