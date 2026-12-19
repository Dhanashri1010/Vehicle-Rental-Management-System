package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehicleStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehicleStatusHistoryRepository extends JpaRepository<VehicleStatusHistory, Long> {

    List<VehicleStatusHistory> findByVehicleIdOrderByCreatedAtDesc(Long vehicleId);
}