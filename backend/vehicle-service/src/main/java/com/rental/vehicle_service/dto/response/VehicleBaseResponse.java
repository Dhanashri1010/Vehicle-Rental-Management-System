package com.rental.vehicle_service.dto.response;

import com.rental.vehicle_service.dto.AccessoryDto;
import com.rental.vehicle_service.dto.EvSpecificationDto;
import com.rental.vehicle_service.dto.PricingDto;
import com.rental.vehicle_service.dto.ProgramDto;
import com.rental.vehicle_service.dto.RentalRulesDto;
import com.rental.vehicle_service.entity.EvSpecification;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehicleAccessory;
import com.rental.vehicle_service.entity.VehiclePhoto;
import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.entity.VehicleProgram;
import com.rental.vehicle_service.entity.VehicleRentalRules;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.PhotoType;
import com.rental.vehicle_service.enums.PurposeTag;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Getter
@Setter
public class VehicleBaseResponse {

    private Long id;
    private Long ownerId;
    private String name;
    private VehicleCategory category;
    private boolean electric;
    private String brand;
    private String model;
    private String variant;
    private Integer manufacturingYear;
    private FuelType fuelType;
    private TransmissionType transmission;
    private Integer engineCapacityCc;
    private Integer seatingCapacity;
    private String colour;
    private BigDecimal mileageKmpl;
    private String description;

    private String city;
    private String area;
    // Exact for the owner, rounded to about 1 km in public responses
    private BigDecimal latitude;
    private BigDecimal longitude;

    private Integer declaredCo2GramsPerKm;
    private String emissionDataSource;

    private Set<PurposeTag> purposes;
    private Set<String> features;
    private List<AccessoryDto> accessories;

    private PricingDto pricing;
    private ProgramDto program;
    private RentalRulesDto rentalRules;
    private EvSpecificationDto evSpecification;
    private List<PhotoResponse> photos;

    protected static void fillCommonFields(VehicleBaseResponse response,
                                           Vehicle vehicle,
                                           VehiclePricing pricing,
                                           VehicleProgram program,
                                           VehicleRentalRules rules,
                                           EvSpecification ev,
                                           List<VehicleAccessory> accessories,
                                           List<VehiclePhoto> photos,
                                           boolean includeOwnerInstructions) {
        response.setId(vehicle.getId());
        response.setOwnerId(vehicle.getOwnerId());
        response.setName(vehicle.getName());
        response.setCategory(vehicle.getCategory());
        response.setElectric(vehicle.getCategory().isElectric());
        response.setBrand(vehicle.getBrand());
        response.setModel(vehicle.getModel());
        response.setVariant(vehicle.getVariant());
        response.setManufacturingYear(vehicle.getManufacturingYear());
        response.setFuelType(vehicle.getFuelType());
        response.setTransmission(vehicle.getTransmission());
        response.setEngineCapacityCc(vehicle.getEngineCapacityCc());
        response.setSeatingCapacity(vehicle.getSeatingCapacity());
        response.setColour(vehicle.getColour());
        response.setMileageKmpl(vehicle.getMileageKmpl());
        response.setDescription(vehicle.getDescription());

        response.setCity(vehicle.getCity());
        response.setArea(vehicle.getArea());
        response.setLatitude(vehicle.getLatitude());
        response.setLongitude(vehicle.getLongitude());

        response.setDeclaredCo2GramsPerKm(vehicle.getDeclaredCo2GramsPerKm());
        response.setEmissionDataSource(vehicle.getEmissionDataSource());

        response.setPurposes(new TreeSet<>(vehicle.getPurposes()));
        response.setFeatures(new TreeSet<>(vehicle.getFeatures()));

        List<VehicleAccessory> safeAccessories = accessories == null ? List.of() : accessories;
        response.setAccessories(safeAccessories.stream()
                .map(AccessoryDto::from)
                .toList());

        response.setPricing(PricingDto.from(pricing));
        response.setProgram(ProgramDto.from(program));
        response.setRentalRules(RentalRulesDto.from(rules, includeOwnerInstructions));
        response.setEvSpecification(EvSpecificationDto.from(ev));

        List<VehiclePhoto> safePhotos = photos == null ? List.of() : photos;
        response.setPhotos(safePhotos.stream()
                .filter(photo -> photo.getPhotoType() != PhotoType.DAMAGE)
                .map(photo -> PhotoResponse.from(vehicle.getId(), photo))
                .toList());
    }
}
