package com.rental.vehicle_service.repository;

import com.rental.vehicle_service.entity.VehicleMaintenance;
import com.rental.vehicle_service.enums.MaintenanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VehicleMaintenanceRepository extends JpaRepository<VehicleMaintenance, Long> {

    // Maintenance records with one of the given statuses that overlap [rangeStart, rangeEnd)
    @Query("select count(m) from VehicleMaintenance m "
            + "where m.vehicle.id = :vehicleId and m.status in :statuses "
            + "and m.startTime < :rangeEnd and m.endTime > :rangeStart")
    long countOverlapping(@Param("vehicleId") Long vehicleId,
                          @Param("statuses") Collection<MaintenanceStatus> statuses,
                          @Param("rangeStart") Instant rangeStart,
                          @Param("rangeEnd") Instant rangeEnd);

    @Query("select m from VehicleMaintenance m "
            + "where m.vehicle.id = :vehicleId and m.status in :statuses "
            + "and m.startTime < :rangeEnd and m.endTime > :rangeStart "
            + "order by m.startTime")
    List<VehicleMaintenance> findOverlapping(@Param("vehicleId") Long vehicleId,
                                             @Param("statuses") Collection<MaintenanceStatus> statuses,
                                             @Param("rangeStart") Instant rangeStart,
                                             @Param("rangeEnd") Instant rangeEnd);

    List<VehicleMaintenance> findByVehicleIdOrderByStartTimeDesc(Long vehicleId);

    Optional<VehicleMaintenance> findByIdAndVehicleId(Long id, Long vehicleId);
}