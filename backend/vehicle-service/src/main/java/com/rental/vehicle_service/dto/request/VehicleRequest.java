package com.rental.vehicle_service.dto.request;

import com.rental.vehicle_service.dto.AccessoryDto;
import com.rental.vehicle_service.dto.EvSpecificationDto;
import com.rental.vehicle_service.dto.ProgramDto;
import com.rental.vehicle_service.dto.RentalRulesDto;
import com.rental.vehicle_service.enums.FuelType;
import com.rental.vehicle_service.enums.PurposeTag;
import com.rental.vehicle_service.enums.TransmissionType;
import com.rental.vehicle_service.enums.VehicleCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Getter
@Setter
public class VehicleRequest {

    // ---------------------------------------------------------------- basic details

    @NotBlank(message = "Vehicle name is required")
    @Size(min = 2, max = 120, message = "Vehicle name must be 2 to 120 characters")
    private String name;

    @NotNull(message = "Vehicle category is required")
    private VehicleCategory category;

    @NotBlank(message = "Brand is required")
    @Size(max = 60, message = "Brand must be at most 60 characters")
    private String brand;

    @NotBlank(message = "Model is required")
    @Size(max = 60, message = "Model must be at most 60 characters")
    private String model;

    @Size(max = 60, message = "Variant must be at most 60 characters")
    private String variant;

    // The year must also not be in the future. That is checked in the service.
    @NotNull(message = "Manufacturing year is required")
    @Min(value = 1980, message = "Manufacturing year must be 1980 or later")
    private Integer manufacturingYear;

    @NotBlank(message = "Registration number is required")
    @Pattern(regexp = "^[A-Za-z0-9 \\-]{6,20}$",
            message = "Registration number may contain only letters, digits, spaces and hyphens (6 to 20 characters)")
    private String registrationNumber;

    @NotNull(message = "Fuel type is required")
    private FuelType fuelType;

    @NotNull(message = "Transmission is required")
    private TransmissionType transmission;

    @Min(value = 1, message = "Engine capacity must be at least 1 cc")
    @Max(value = 10000, message = "Engine capacity cannot be more than 10000 cc")
    private Integer engineCapacityCc;

    @NotNull(message = "Seating capacity is required")
    @Min(value = 1, message = "Seating capacity must be at least 1")
    @Max(value = 12, message = "Seating capacity cannot be more than 12")
    private Integer seatingCapacity;

    @NotBlank(message = "Colour is required")
    @Size(max = 40, message = "Colour must be at most 40 characters")
    private String colour;

    @DecimalMin(value = "0.1", message = "Mileage must be at least 0.1 km per litre")
    @Digits(integer = 3, fraction = 2, message = "Mileage can have at most 3 digits and 2 decimals")
    private BigDecimal mileageKmpl;

    @Size(max = 2000, message = "Description must be at most 2000 characters")
    private String description;

    // ---------------------------------------------------------------- location

    @NotBlank(message = "City is required")
    @Size(max = 60, message = "City must be at most 60 characters")
    private String city;

    @NotBlank(message = "Area is required")
    @Size(max = 80, message = "Area must be at most 80 characters")
    private String area;

    // Latitude and longitude must be given together (checked in the service)
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    @Digits(integer = 3, fraction = 6, message = "Latitude can have at most 6 decimals")
    private BigDecimal latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    @Digits(integer = 3, fraction = 6, message = "Longitude can have at most 6 decimals")
    private BigDecimal longitude;

    // The exact address. It stays private and is never shown in public responses.
    @NotBlank(message = "Pickup address is required")
    @Size(max = 300, message = "Pickup address must be at most 300 characters")
    private String pickupAddress;

    // ---------------------------------------------------------------- environmental data (optional)

    // Give it only if you have a reliable figure. If you give it, also give the source.
    @Min(value = 0, message = "CO2 emission cannot be negative")
    @Max(value = 1000, message = "CO2 emission cannot be more than 1000 g per km")
    private Integer declaredCo2GramsPerKm;

    @Size(max = 200, message = "Emission data source must be at most 200 characters")
    private String emissionDataSource;

    // ---------------------------------------------------------------- tags and lists
    // When updating: a list you leave out stays as it is. A list you send replaces the old one.
    // Send an empty list [] to clear it.

    private Set<PurposeTag> purposes;

    @Size(max = 20, message = "You can add at most 20 features")
    private Set<@NotBlank(message = "A feature cannot be blank")
    @Size(max = 60, message = "A feature must be at most 60 characters") String> features;

    @Size(max = 10, message = "You can add at most 10 accessories")
    private List<@Valid AccessoryDto> accessories;

    // ---------------------------------------------------------------- optional sections
    // When updating: a section you leave out stays as it is.

    @Valid
    private ProgramDto program;

    @Valid
    private RentalRulesDto rentalRules;

    // Only for electric vehicles
    @Valid
    private EvSpecificationDto evSpecification;
}