package com.rental.order_service.enums;

public enum BookingStatus {
    PENDING, CONFIRMED, CANCELLED, COMPLETED;
    public boolean canChangeTo(BookingStatus next) {
        return switch (this) {
            case PENDING -> next == CONFIRMED || next == CANCELLED;
            case CONFIRMED -> next == COMPLETED || next == CANCELLED;
            case CANCELLED, COMPLETED -> false;
        };
    }
}
