package com.bigfito.booking.domain;

/**
 * Reason why a booking failed. Values match the contract events and the database {@code CHECK} constraint.
 */
public enum BookingFailureReason {
    SEATS_UNAVAILABLE,
    PAYMENT_DECLINED,
    BOOKING_EXPIRED
}
