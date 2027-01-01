package com.rental.order_service.controller;

import com.rental.order_service.dto.*;
import com.rental.order_service.enums.BookingStatus;
import com.rental.order_service.security.AuthUser;
import com.rental.order_service.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class BookingController {
    private final BookingService service;

    @PostMapping("/api/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody CreateBookingRequest r) {
        return service.create(user, r);
    }

    @GetMapping("/api/bookings")
    public List<BookingResponse> mine(@AuthenticationPrincipal AuthUser user,
                                      @RequestParam(name = "status", required = false) BookingStatus status) {
        return service.mine(user, status);
    }

    @GetMapping("/api/bookings/history")
    public List<BookingResponse> history(@AuthenticationPrincipal AuthUser user) { return service.history(user); }

    @GetMapping("/api/bookings/{id}")
    public BookingResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable("id") Long id) {
        return service.get(user, id);
    }

    @PutMapping("/api/bookings/{id}")
    public BookingResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable("id") Long id,
                                  @Valid @RequestBody UpdateBookingRequest r) {
        return service.update(user, id, r);
    }

    @PostMapping("/api/bookings/{id}/cancel")
    public BookingResponse cancel(@AuthenticationPrincipal AuthUser user, @PathVariable("id") Long id) {
        return service.changeStatus(user, id, BookingStatus.CANCELLED);
    }

    @PostMapping("/api/bookings/{id}/confirm")
    public BookingResponse confirm(@AuthenticationPrincipal AuthUser user, @PathVariable("id") Long id) {
        return service.changeStatus(user, id, BookingStatus.CONFIRMED);
    }

    @PostMapping("/api/bookings/{id}/complete")
    public BookingResponse complete(@AuthenticationPrincipal AuthUser user, @PathVariable("id") Long id) {
        return service.changeStatus(user, id, BookingStatus.COMPLETED);
    }

    @GetMapping("/api/admin/bookings")
    public List<BookingResponse> byStatus(@RequestParam("status") BookingStatus status) {
        return service.byStatus(status);
    }
}
