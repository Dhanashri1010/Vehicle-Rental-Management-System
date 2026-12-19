package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.entity.EvSpecification;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.PhotoType;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import com.rental.vehicle_service.enums.VerificationStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
public class PublicVehicleSummaryResponse {

    private Long id;
    private String name;
    private VehicleCategory category;
    private boolean electric;
    private String brand;
    private String model;
    private String variant;
    private Integer manufacturingYear;
    private FuelType fuelType;
    private TransmissionType transmission;
    private Integer seatingCapacity;
    private String city;
    private String area;
    private BigDecimal hourlyPrice;
    private BigDecimal dailyPrice;
    private BigDecimal securityDeposit;
    private Integer estimatedRangeKm;
    private String primaryPhotoUrl;
    private boolean verifiedBadge;

    public static PublicVehicleSummaryResponse from(Vehicle vehicle,
                                                    VehiclePricing pricing,
                                                    EvSpecification ev,
                                                    List<VehiclePhoto> photos) {
        PublicVehicleSummaryResponse response = new PublicVehicleSummaryResponse();
        response.setId(vehicle.getId());
        response.setName(vehicle.getName());
        response.setCategory(vehicle.getCategory());
        response.setElectric(vehicle.getCategory().isElectric());
        response.setBrand(vehicle.getBrand());
        response.setModel(vehicle.getModel());
        response.setVariant(vehicle.getVariant());
        response.setManufacturingYear(vehicle.getManufacturingYear());
        response.setFuelType(vehicle.getFuelType());
        response.setTransmission(vehicle.getTransmission());
        response.setSeatingCapacity(vehicle.getSeatingCapacity());
        response.setCity(vehicle.getCity());
        response.setArea(vehicle.getArea());
        response.setVerifiedBadge(vehicle.getVerificationStatus() == VerificationStatus.APPROVED);

        if (pricing != null) {
            response.setHourlyPrice(pricing.getHourlyPrice());
            response.setDailyPrice(pricing.getDailyPrice());
            response.setSecurityDeposit(pricing.getSecurityDeposit());
        }
        if (ev != null) {
            response.setEstimatedRangeKm(ev.getEstimatedRangeKm());
        }

        VehiclePhoto chosenPhoto = findDisplayPhoto(photos);
        if (chosenPhoto != null) {
            response.setPrimaryPhotoUrl(
                    "/api/vehicles/" + vehicle.getId() + "/photos/" + chosenPhoto.getId() + "/file");
        }
        return response;
    }

    private static VehiclePhoto findDisplayPhoto(List<VehiclePhoto> photos) {
        if (photos == null) {
            return null;
        }
        VehiclePhoto firstNonDamage = null;
        for (VehiclePhoto photo : photos) {
            if (photo.getPhotoType() == PhotoType.DAMAGE) {
                continue;
            }
            if (photo.isPrimaryPhoto()) {
                return photo;
            }
            if (firstNonDamage == null) {
                firstNonDamage = photo;
            }
        }
        return firstNonDamage;
    }
}
