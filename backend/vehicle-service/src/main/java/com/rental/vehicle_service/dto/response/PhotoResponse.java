package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.enums.PhotoType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PhotoResponse {

    private Long id;
    private PhotoType photoType;
    private boolean primaryPhoto;
    private int sortOrder;

    // The address that serves the image file, for example /api/vehicles/5/photos/12/file
    private String url;

    public static PhotoResponse from(Long vehicleId, VehiclePhoto photo) {
        PhotoResponse response = new PhotoResponse();
        response.setId(photo.getId());
        response.setPhotoType(photo.getPhotoType());
        response.setPrimaryPhoto(photo.isPrimaryPhoto());
        response.setSortOrder(photo.getSortOrder());
        response.setUrl("/api/vehicles/" + vehicleId + "/photos/" + photo.getId() + "/file");
        return response;
    }
}