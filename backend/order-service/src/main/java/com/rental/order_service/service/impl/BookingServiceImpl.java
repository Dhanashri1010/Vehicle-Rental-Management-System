package com.rental.order_service.service.impl;

import com.rental.order_service.client.*;
import com.rental.order_service.dto.*;
import com.rental.order_service.entity.Booking;
import com.rental.order_service.enums.*;
import com.rental.order_service.exception.*;
import com.rental.order_service.repository.*;
import com.rental.order_service.security.AuthUser;
import com.rental.order_service.service.*;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {
    private static final List<BookingStatus> BLOCKING = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final BookingRepository bookings;
    private final VehicleLockRepository locks;
    private final VehicleClient vehicleClient;
    private final IdentityClient identityClient;
    private final PriceCalculator calculator;
    private final TransactionTemplate tx;

    @Override
    public BookingResponse create(AuthUser user, CreateBookingRequest r) {
        verify(user);
        Booking b = new Booking();
        b.setUserId(user.getUserId());
        b.setVehicleId(r.getVehicleId());
        // Remote calls happen before the transaction so the database lock is held briefly
        applyQuote(b, r.getRentalType(), r.getStartTime(), r.getEndTime());
        Booking saved = tx.execute(s -> {
            lockAndCheck(b.getVehicleId(), b.getStartTime(), b.getEndTime(), null);
            return bookings.save(b);
        });
        log.info("Booking {} created for vehicle {}", saved.getId(), saved.getVehicleId());
        return BookingResponse.from(saved);
    }

    @Override
    public BookingResponse update(AuthUser user, Long id, UpdateBookingRequest r) {
        verify(user);
        Booking b = find(user, id);
        if (b.getStatus() != BookingStatus.PENDING)
            throw new InvalidBookingStatusException("Only PENDING bookings can be updated");
        applyQuote(b, r.getRentalType(), r.getStartTime(), r.getEndTime());
        // @Version rejects this save if the booking changed after we read it
        Booking saved = tx.execute(s -> {
            lockAndCheck(b.getVehicleId(), b.getStartTime(), b.getEndTime(), id);
            return bookings.saveAndFlush(b);
        });
        return BookingResponse.from(saved);
    }

    @Override
    public BookingResponse changeStatus(AuthUser user, Long id, BookingStatus next) {
        IdentityUserResponse current = verify(user);
        if (next != BookingStatus.CANCELLED && !current.getRoles().contains("ADMIN"))
            throw new InvalidSessionException("Your account no longer has the ADMIN role");
        Booking b = find(user, id);
        Instant now = Instant.now();
        if (!b.getStatus().canChangeTo(next)) {
            String message = "Cannot change a " + b.getStatus() + " booking to " + next;
            if (next == BookingStatus.CANCELLED) throw new BookingCancellationException(message);
            throw new InvalidBookingStatusException(message);
        }
        if (next == BookingStatus.CANCELLED && b.getStatus() == BookingStatus.CONFIRMED
                && !b.getStartTime().isAfter(now) && !user.isAdmin())
            throw new BookingCancellationException("The rental has already started");
        if (next == BookingStatus.CONFIRMED && !b.getEndTime().isAfter(now))
            throw new InvalidBookingStatusException("The rental period has already ended");
        if (next == BookingStatus.COMPLETED && b.getStartTime().isAfter(now))
            throw new InvalidBookingStatusException("The rental has not started yet");
        b.setStatus(next);
        return BookingResponse.from(bookings.saveAndFlush(b));
    }

    @Override
    public BookingResponse get(AuthUser user, Long id) { return BookingResponse.from(find(user, id)); }

    @Override
    public List<BookingResponse> mine(AuthUser user, BookingStatus status) {
        return map(status == null
                ? bookings.findByUserIdOrderByCreatedAtDesc(user.getUserId())
                : bookings.findByUserIdAndStatusInOrderByCreatedAtDesc(user.getUserId(), List.of(status)));
    }

    @Override
    public List<BookingResponse> history(AuthUser user) {
        return map(bookings.findByUserIdAndStatusInOrderByCreatedAtDesc(user.getUserId(),
                List.of(BookingStatus.COMPLETED, BookingStatus.CANCELLED)));
    }

    @Override
    public List<BookingResponse> byStatus(BookingStatus status) {
        return map(bookings.findByStatusOrderByCreatedAtDesc(status));
    }

    private List<BookingResponse> map(List<Booking> list) { return list.stream().map(BookingResponse::from).toList(); }

    /** Other users get "not found" so that booking IDs are not revealed. */
    private Booking find(AuthUser user, Long id) {
        return bookings.findById(id)
                .filter(b -> user.isAdmin() || b.getUserId().equals(user.getUserId()))
                .orElseThrow(() -> new BookingNotFoundException("Booking not found with id " + id));
    }

    private void lockAndCheck(Long vehicleId, Instant start, Instant end, Long excludeId) {
        locks.lock(vehicleId);
        if (bookings.countOverlapping(vehicleId, start, end, BLOCKING, excludeId) > 0)
            throw new VehicleNotAvailableException("Vehicle is already booked for this period");
    }

    private void applyQuote(Booking b, RentalType type, Instant start, Instant end) {
        long units = calculator.units(type, start, end);
        VehicleResponse vehicle;
        AvailabilityResponse availability;
        try {
            vehicle = vehicleClient.getVehicle(b.getVehicleId());
            availability = vehicleClient.checkAvailability(b.getVehicleId(), start.toString(), end.toString());
        } catch (FeignException.NotFound ex) {
            throw new VehicleNotAvailableException("Vehicle does not exist or is not active");
        } catch (FeignException ex) {
            log.warn("Vehicle Service call failed with status {}", ex.status());
            throw new VehicleServiceException("Vehicle Service is unavailable. Please try again later.");
        }
        if (!availability.isAvailable()) throw new VehicleNotAvailableException(availability.getReason());
        if (vehicle.getPricing() == null) throw new VehicleNotAvailableException("Vehicle has no pricing");
        calculator.checkLimits(vehicle.getPricing(), start, end);
        BigDecimal price = calculator.unitPrice(type, vehicle.getPricing());
        BigDecimal deposit = vehicle.getPricing().getSecurityDeposit();
        b.setVehicleName(vehicle.getName());
        b.setRentalType(type);
        b.setStartTime(start);
        b.setEndTime(end);
        b.setBilledUnits(units);
        b.setUnitPrice(price);
        b.setTotalPrice(price.multiply(BigDecimal.valueOf(units)));
        b.setSecurityDeposit(deposit == null ? BigDecimal.ZERO : deposit);
    }

    /** Rejects revoked tokens and suspended accounts, which a local JWT check cannot detect. */
    private IdentityUserResponse verify(AuthUser user) {
        IdentityUserResponse current;
        try {
            current = identityClient.getCurrentUser("Bearer " + user.getToken());
        } catch (FeignException.Unauthorized | FeignException.Forbidden | FeignException.NotFound ex) {
            throw new InvalidSessionException("Your session is no longer valid. Please log in again.");
        } catch (FeignException ex) {
            throw new IdentityServiceException("Identity Service is unavailable. Please try again later.");
        }
        if (current == null || !user.getUserId().equals(current.getId())
                || current.getRoles() == null || !"ACTIVE".equals(current.getAccountStatus()))
            throw new InvalidSessionException("Your account could not be verified");
        return current;
    }
}
