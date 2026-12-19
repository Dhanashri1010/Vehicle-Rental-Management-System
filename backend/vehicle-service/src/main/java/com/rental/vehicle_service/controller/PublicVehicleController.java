package com.rental.vehicle_service.controller;

import com.rental.vehicle_service.dto.response.AvailabilityCheckResponse;
import com.rental.vehicle_service.dto.response.PageResponse;
import com.rental.vehicle_service.dto.response.PublicVehicleSummaryResponse;
import com.rental.vehicle_service.dto.response.StoredFileResource;
import com.rental.vehicle_service.dto.response.VehiclePublicResponse;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.service.VehicleAvailabilityService;
import com.rental.vehicle_service.service.VehiclePhotoService;
import com.rental.vehicle_service.service.VehicleQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
public class PublicVehicleController {

    private final VehiclePhotoService vehiclePhotoService;
    private final VehicleAvailabilityService vehicleAvailabilityService;
    private final VehicleQueryService vehicleQueryService;

    @GetMapping
    public PageResponse<PublicVehicleSummaryResponse> searchVehicles(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) VehicleCategory category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) FuelType fuelType,
            @RequestParam(required = false) TransmissionType transmission,
            @RequestParam(required = false) BigDecimal minDailyPrice,
            @RequestParam(required = false) BigDecimal maxDailyPrice,
            @RequestParam(required = false) Boolean electric,
            @RequestParam(required = false) Integer minRangeKm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        return vehicleQueryService.searchPublicVehicles(
                city, area, category, brand, fuelType, transmission,
                minDailyPrice, maxDailyPrice, electric, minRangeKm,
                page, size, sortBy, direction);
    }

    @GetMapping("/{vehicleId}")
    public VehiclePublicResponse getPublicVehicle(@PathVariable Long vehicleId) {
        return vehicleQueryService.getPublicVehicle(vehicleId);
    }

    @GetMapping("/{vehicleId}/availability")
    public AvailabilityCheckResponse checkAvailability(
            @PathVariable Long vehicleId,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        return vehicleAvailabilityService.checkAvailability(vehicleId, startTime, endTime);
    }

    @GetMapping("/{vehicleId}/photos/{photoId}/file")
    public ResponseEntity<Resource> viewPublicPhoto(@PathVariable Long vehicleId,
                                                    @PathVariable Long photoId) {
        StoredFileResource file = vehiclePhotoService.loadPublicPhotoFile(vehicleId, photoId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFileName() + "\"")
                .body(file.getResource());
    }
}
