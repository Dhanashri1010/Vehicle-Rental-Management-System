package com.rental.order_service.entity;

import com.rental.order_service.enums.*;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bookings", indexes = {
        @Index(name = "idx_booking_user", columnList = "user_id, status"),
        @Index(name = "idx_booking_vehicle", columnList = "vehicle_id, start_time, end_time")})
@Getter @Setter
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, updatable = false) private Long userId;
    @Column(nullable = false, updatable = false) private Long vehicleId;
    @Column(nullable = false, length = 150) private String vehicleName;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private RentalType rentalType;
    @Column(nullable = false) private Instant startTime;
    @Column(nullable = false) private Instant endTime;
    @Column(nullable = false) private long billedUnits;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal totalPrice;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal securityDeposit;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12)
    private BookingStatus status = BookingStatus.PENDING;
    @Column(nullable = false, updatable = false) private Instant createdAt;
    private Instant updatedAt;
    @Version private Long version;

    @PrePersist void onCreate() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }
}
