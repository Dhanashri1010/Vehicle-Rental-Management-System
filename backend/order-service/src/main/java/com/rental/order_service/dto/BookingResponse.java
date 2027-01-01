package com.rental.order_service.dto;

import com.rental.order_service.entity.Booking;
import com.rental.order_service.enums.*;
import lombok.*;
import org.springframework.beans.BeanUtils;
import java.math.BigDecimal;
import java.time.Instant;

@Getter @Setter
public class BookingResponse {
    private Long id, userId, vehicleId;
    private String vehicleName;
    private RentalType rentalType;
    private Instant startTime, endTime, createdAt, updatedAt;
    private long billedUnits;
    private BigDecimal unitPrice, totalPrice, securityDeposit;
    private BookingStatus status;

    public static BookingResponse from(Booking b) {
        BookingResponse r = new BookingResponse();
        BeanUtils.copyProperties(b, r);
        return r;
    }
}
