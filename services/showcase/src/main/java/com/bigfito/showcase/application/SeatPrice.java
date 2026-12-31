package com.bigfito.showcase.application;

/**
 * Price of any seat. The server sets it: the booking API accepts whatever amount it receives.
 */
public record SeatPrice(long value) {

    public long of(int seats) {
        return Math.multiplyExact(value, seats);
    }
}
