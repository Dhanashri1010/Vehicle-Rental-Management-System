package com.rental.order_service.service;

import com.rental.order_service.dto.*;
import com.rental.order_service.enums.BookingStatus;
import com.rental.order_service.security.AuthUser;
import java.util.List;

public interface BookingService {
    BookingResponse create(AuthUser user, CreateBookingRequest request);
    BookingResponse get(AuthUser user, Long id);
    List<BookingResponse> mine(AuthUser user, BookingStatus status);
    List<BookingResponse> history(AuthUser user);
    List<BookingResponse> byStatus(BookingStatus status);
    BookingResponse update(AuthUser user, Long id, UpdateBookingRequest request);
    BookingResponse changeStatus(AuthUser user, Long id, BookingStatus next);
}
