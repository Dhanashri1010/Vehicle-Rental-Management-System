package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehicleAccessory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VehicleAccessoryRepository extends JpaRepository<VehicleAccessory, Long> {

    List<VehicleAccessory> findByVehicleId(Long vehicleId);

    // Used to replace the whole accessory list when an owner updates it
    void deleteByVehicleId(Long vehicleId);
}