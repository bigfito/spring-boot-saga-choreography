package com.bigfito.booking.entity;

/**
 * Life cycle of a booking: it starts as PENDING and ends once, as CONFIRMED or FAILED.
 */
public enum BookingStatus {
    PENDING,
    CONFIRMED,
    FAILED
}
