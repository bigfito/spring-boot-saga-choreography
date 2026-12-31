package com.bigfito.inventory.domain;

/**
 * Outcome of a booking in the seat inventory. Values match the contract events and the database {@code CHECK}
 * constraint.
 */
public enum ReservationStatus {
    LOCKED,
    REJECTED,
    CONFIRMED,
    RELEASED
}
