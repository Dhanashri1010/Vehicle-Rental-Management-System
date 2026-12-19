package com.rental.vehicle_service.service;

import com.rental.vehicle_service.dto.PricingDto;
import com.rental.vehicle_service.entity.Vehicle;
import com.rental.vehicle_service.entity.VehiclePricing;
import com.rental.vehicle_service.enums.CancellationPolicy;
import com.rental.vehicle_service.enums.ListingStatus;
import com.rental.vehicle_service.exception.InvalidVehiclePricingException;
import com.rental.vehicle_service.exception.InvalidVehicleStatusException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.exception.VehicleNotFoundException;
import com.rental.vehicle_service.repository.VehiclePricingRepository;
import com.rental.vehicle_service.repository.VehicleRepository;
import com.rental.vehicle_service.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class VehiclePricingService {

    private final VehicleRepository vehicleRepository;
    private final VehiclePricingRepository vehiclePricingRepository;
    private final IdentityVerificationService identityVerificationService;

    @Transactional
    public PricingDto updatePricing(AuthenticatedUser user, Long vehicleId, PricingDto request) {
        identityVerificationService.requireRole(user, "OWNER");

        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleId));

        if (!vehicle.getOwnerId().equals(user.getUserId())) {
            throw new UnauthorizedVehicleAccessException("You do not own this vehicle");
        }
        if (vehicle.getListingStatus() == ListingStatus.ARCHIVED) {
            throw new InvalidVehicleStatusException("An archived vehicle cannot be changed");
        }

        VehiclePricing saved = validateAndSavePricing(vehicle, request);
        return PricingDto.from(saved);
    }

    @Transactional
    public VehiclePricing validateAndSavePricing(Vehicle vehicle, PricingDto request) {
        validatePricing(request);

        VehiclePricing pricing = vehiclePricingRepository.findByVehicleId(vehicle.getId()).orElse(null);
        if (pricing == null) {
            pricing = new VehiclePricing();
            pricing.setVehicle(vehicle);
        }

        pricing.setHourlyPrice(request.getHourlyPrice());
        pricing.setDailyPrice(request.getDailyPrice());
        pricing.setWeeklyPrice(request.getWeeklyPrice());
        pricing.setMonthlyPrice(request.getMonthlyPrice());
        pricing.setSecurityDeposit(request.getSecurityDeposit() == null
                ? BigDecimal.ZERO : request.getSecurityDeposit());
        pricing.setIncludedKmPerDay(request.getIncludedKmPerDay());
        pricing.setExtraKmCharge(request.getExtraKmCharge());
        pricing.setLateReturnChargePerHour(request.getLateReturnChargePerHour());
        pricing.setInsuranceChargePerDay(request.getInsuranceChargePerDay());
        pricing.setMinRentalHours(request.getMinRentalHours() == null ? 1 : request.getMinRentalHours());
        pricing.setMaxRentalHours(request.getMaxRentalHours());
        pricing.setDeliveryAvailable(request.isDeliveryAvailable());
        pricing.setDeliveryCharge(request.isDeliveryAvailable() ? request.getDeliveryCharge() : null);
        pricing.setCancellationPolicy(request.getCancellationPolicy() == null
                ? CancellationPolicy.MODERATE : request.getCancellationPolicy());
        pricing.setCancellationInstructions(trimToNull(request.getCancellationInstructions()));

        return vehiclePricingRepository.save(pricing);
    }

    public void validatePricing(PricingDto pricing) {
        if (pricing.getHourlyPrice() == null && pricing.getDailyPrice() == null
                && pricing.getWeeklyPrice() == null && pricing.getMonthlyPrice() == null) {
            throw new InvalidVehiclePricingException(
                    "At least one rental price (hourly, daily, weekly or monthly) is required");
        }

        int minHours = pricing.getMinRentalHours() == null ? 1 : pricing.getMinRentalHours();
        if (pricing.getMaxRentalHours() != null && pricing.getMaxRentalHours() < minHours) {
            throw new InvalidVehiclePricingException(
                    "The maximum rental duration cannot be shorter than the minimum rental duration");
        }

        if (pricing.getIncludedKmPerDay() != null && pricing.getExtraKmCharge() == null) {
            throw new InvalidVehiclePricingException(
                    "An extra kilometre charge is required when a daily kilometre limit is set");
        }
        if (pricing.getIncludedKmPerDay() == null && pricing.getExtraKmCharge() != null) {
            throw new InvalidVehiclePricingException(
                    "An extra kilometre charge needs an included daily kilometre limit");
        }

        if (pricing.isDeliveryAvailable() && pricing.getDeliveryCharge() == null) {
            throw new InvalidVehiclePricingException(
                    "A delivery charge is required when delivery is available (use 0 for free delivery)");
        }
        if (!pricing.isDeliveryAvailable() && pricing.getDeliveryCharge() != null) {
            throw new InvalidVehiclePricingException("A delivery charge is only allowed when delivery is available");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
