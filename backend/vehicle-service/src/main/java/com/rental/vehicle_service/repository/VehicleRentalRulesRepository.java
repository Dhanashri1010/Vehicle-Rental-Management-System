package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehicleRentalRules;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehicleRentalRulesRepository extends JpaRepository<VehicleRentalRules, Long> {

    Optional<VehicleRentalRules> findByVehicleId(Long vehicleId);
}