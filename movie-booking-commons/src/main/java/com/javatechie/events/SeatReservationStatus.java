package com.javatechie.events;

/**
 * Steps of a seat reservation as announced by seat-inventory-service, which owns the outcome of the saga.
 */
public enum SeatReservationStatus {

    /** Seats are held for the booking: payment-service must charge it. */
    LOCKED,

    /** Seats could not be held: the booking failed and nothing was charged. */
    REJECTED,

    /** Payment succeeded and the seats are sold: the booking is confirmed. */
    CONFIRMED,

    /** Held seats were given back (payment declined or saga expired): the booking failed, refund if charged. */
    RELEASED
}
