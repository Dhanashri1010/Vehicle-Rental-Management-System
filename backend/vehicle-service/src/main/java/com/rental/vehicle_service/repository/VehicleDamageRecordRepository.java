package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehicleDamageRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleDamageRecordRepository extends JpaRepository<VehicleDamageRecord, Long> {

    List<VehicleDamageRecord> findByVehicleIdOrderByCreatedAtDesc(Long vehicleId);

    Optional<VehicleDamageRecord> findByIdAndVehicleId(Long id, Long vehicleId);
}