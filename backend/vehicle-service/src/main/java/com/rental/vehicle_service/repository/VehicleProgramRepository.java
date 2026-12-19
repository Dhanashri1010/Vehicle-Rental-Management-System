package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehicleProgram;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehicleProgramRepository extends JpaRepository<VehicleProgram, Long> {

    Optional<VehicleProgram> findByVehicleId(Long vehicleId);
}