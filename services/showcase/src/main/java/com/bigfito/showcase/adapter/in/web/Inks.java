package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.domain.SagaStep;

import java.util.List;

/**
 * State of the three inks of a ticket.
 */
public record Inks(Ink booking, Ink inventory, Ink payment) {

    public static final Inks EMPTY = new Inks(Ink.NONE, Ink.NONE, Ink.NONE);
    public static final Inks FULL = new Inks(Ink.SOLID, Ink.SOLID, Ink.SOLID);

    static Inks after(List<SagaStep> steps) {
        Inks inks = EMPTY;
        for (SagaStep step : steps) {
            inks = inks.print(step);
        }
        return inks;
    }

    private Inks print(SagaStep step) {
        return switch (step) {
            case BOOKING_CREATED -> new Inks(Ink.HALFTONE, inventory, payment);
            case SEATS_LOCKED -> new Inks(booking, Ink.HALFTONE, payment);
            case PAYMENT_COMPLETED -> new Inks(booking, inventory, Ink.SOLID);
            case SEATS_SOLD -> new Inks(booking, Ink.SOLID, payment);
            // The compensation: the seats are free again and any charge is refunded.
            case SEATS_RELEASED, SEATS_EXPIRED -> new Inks(booking, Ink.NONE, Ink.NONE);
            case BOOKING_CONFIRMED, BOOKING_FAILED -> new Inks(Ink.SOLID, inventory, payment);
            case SEATS_REJECTED, SEATS_TOO_LATE, PAYMENT_DECLINED, PAYMENT_SILENT -> this;
        };
    }
}
