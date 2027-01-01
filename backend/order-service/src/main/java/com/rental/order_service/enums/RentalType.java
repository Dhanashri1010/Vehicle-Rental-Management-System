package com.rental.order_service.enums;

public enum RentalType {
    HOURLY(1), DAILY(24), WEEKLY(168), MONTHLY(720);
    private final int hours;
    RentalType(int hours) { this.hours = hours; }
    public int getHours() { return hours; }
}
