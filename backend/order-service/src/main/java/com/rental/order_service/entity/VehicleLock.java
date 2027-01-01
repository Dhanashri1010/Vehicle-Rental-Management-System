package com.rental.order_service.entity;

import jakarta.persistence.*;

/** One row per vehicle, so concurrent bookings of the same vehicle wait for each other. */
@Entity
@Table(name = "vehicle_booking_locks")
public class VehicleLock {
    @Id @Column(name = "vehicle_id") private Long vehicleId;
}
