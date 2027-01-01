package com.rental.order_service.repository;

import com.rental.order_service.entity.VehicleLock;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface VehicleLockRepository extends JpaRepository<VehicleLock, Long> {
    /** Takes an exclusive row lock that is held until the transaction ends. */
    @Modifying
    @Query(value = "INSERT INTO vehicle_booking_locks (vehicle_id) VALUES (:id) "
            + "ON DUPLICATE KEY UPDATE vehicle_id = vehicle_id", nativeQuery = true)
    void lock(@Param("id") Long vehicleId);
}
