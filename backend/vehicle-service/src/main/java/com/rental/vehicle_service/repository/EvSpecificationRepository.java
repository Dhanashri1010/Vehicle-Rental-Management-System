package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.EvSpecification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EvSpecificationRepository extends JpaRepository<EvSpecification, Long> {

    Optional<EvSpecification> findByVehicleId(Long vehicleId);
}