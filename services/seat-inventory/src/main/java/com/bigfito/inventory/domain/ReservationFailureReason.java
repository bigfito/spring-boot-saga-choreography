package com.bigfito.inventory.domain;

/**
 * Reason why a seat reservation was rejected or released. Values match the contract events and the database
 * {@code CHECK} constraint.
 */
public enum ReservationFailureReason {
    SEATS_UNAVAILABLE,
    PAYMENT_DECLINED,
    BOOKING_EXPIRED
}
