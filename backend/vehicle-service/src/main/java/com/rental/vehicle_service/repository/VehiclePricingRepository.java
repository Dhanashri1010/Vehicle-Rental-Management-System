package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehiclePricing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehiclePricingRepository extends JpaRepository<VehiclePricing, Long> {

    Optional<VehiclePricing> findByVehicleId(Long vehicleId);
}