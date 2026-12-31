package com.javatechie.events;

/**
 * Why a booking ended without seats.
 */
public enum FailureReason {
    SEATS_UNAVAILABLE,
    PAYMENT_DECLINED,
    BOOKING_EXPIRED
}
