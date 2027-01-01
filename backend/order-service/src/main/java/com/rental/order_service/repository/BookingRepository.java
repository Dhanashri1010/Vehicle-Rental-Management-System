package com.rental.order_service.repository;

import com.rental.order_service.entity.Booking;
import com.rental.order_service.enums.BookingStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.*;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Booking> findByUserIdAndStatusInOrderByCreatedAtDesc(Long userId, Collection<BookingStatus> statuses);
    List<Booking> findByStatusOrderByCreatedAtDesc(BookingStatus status);

    @Query("select count(b) from Booking b where b.vehicleId = :vehicleId and b.status in :statuses "
            + "and b.startTime < :end and b.endTime > :start and (:excludeId is null or b.id <> :excludeId)")
    long countOverlapping(@Param("vehicleId") Long vehicleId, @Param("start") Instant start,
                          @Param("end") Instant end, @Param("statuses") Collection<BookingStatus> statuses,
                          @Param("excludeId") Long excludeId);
}
