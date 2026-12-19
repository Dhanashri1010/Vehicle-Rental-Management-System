package com.rental.vehicle_service.repository;


import com.rental.vehicle_service.entity.VehicleAvailabilityBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface VehicleAvailabilityBlockRepository extends JpaRepository<VehicleAvailabilityBlock, Long> {

    // How many existing blocks overlap the period [rangeStart, rangeEnd)
    @Query("select count(b) from VehicleAvailabilityBlock b "
            + "where b.vehicle.id = :vehicleId and b.startTime < :rangeEnd and b.endTime > :rangeStart")
    long countOverlapping(@Param("vehicleId") Long vehicleId,
                          @Param("rangeStart") Instant rangeStart,
                          @Param("rangeEnd") Instant rangeEnd);

    // The blocks that touch the period, in date order (used for the calendar)
    @Query("select b from VehicleAvailabilityBlock b "
            + "where b.vehicle.id = :vehicleId and b.startTime < :rangeEnd and b.endTime > :rangeStart "
            + "order by b.startTime")
    List<VehicleAvailabilityBlock> findOverlapping(@Param("vehicleId") Long vehicleId,
                                                   @Param("rangeStart") Instant rangeStart,
                                                   @Param("rangeEnd") Instant rangeEnd);

    List<VehicleAvailabilityBlock> findByVehicleIdOrderByStartTimeAsc(Long vehicleId);

    Optional<VehicleAvailabilityBlock> findByIdAndVehicleId(Long id, Long vehicleId);
}