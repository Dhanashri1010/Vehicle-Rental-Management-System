package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehiclePhoto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehiclePhotoRepository extends JpaRepository<VehiclePhoto, Long> {

    List<VehiclePhoto> findByVehicleIdOrderBySortOrderAsc(Long vehicleId);

    long countByVehicleId(Long vehicleId);

    // Finds a photo only if it belongs to the given vehicle
    Optional<VehiclePhoto> findByIdAndVehicleId(Long id, Long vehicleId);

    List<VehiclePhoto> findByVehicleIdAndPrimaryPhotoTrue(Long vehicleId);

    List<VehiclePhoto> findByVehicleIdAndDamageRecordIdOrderBySortOrderAsc(Long vehicleId, Long damageRecordId);
}