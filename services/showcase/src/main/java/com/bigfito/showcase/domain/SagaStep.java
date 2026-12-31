package com.bigfito.showcase.domain;

import static com.bigfito.showcase.domain.Participant.BOOKING;
import static com.bigfito.showcase.domain.Participant.INVENTORY;
import static com.bigfito.showcase.domain.Participant.PAYMENT;

/**
 * Everything a service can do in a saga, with the position in which it happens and the status that it stores.
 * The position puts the steps in order: they come from different topics, so they can arrive out of order.
 */
public enum SagaStep {
    BOOKING_CREATED(1, BOOKING, "PENDING"),
    SEATS_LOCKED(2, INVENTORY, "LOCKED"),
    SEATS_REJECTED(2, INVENTORY, "REJECTED"),
    /** The booking reached the inventory after its deadline. */
    SEATS_TOO_LATE(2, INVENTORY, "REJECTED"),
    PAYMENT_COMPLETED(3, PAYMENT, "COMPLETED"),
    PAYMENT_DECLINED(3, PAYMENT, "DECLINED"),
    /** Only in the simulated outage: payment-service stores nothing. */
    PAYMENT_SILENT(3, PAYMENT, null),
    SEATS_SOLD(4, INVENTORY, "CONFIRMED"),
    SEATS_RELEASED(4, INVENTORY, "RELEASED"),
    /** Released by the inventory itself, because nobody paid before the deadline. */
    SEATS_EXPIRED(4, INVENTORY, "RELEASED"),
    BOOKING_CONFIRMED(5, BOOKING, "CONFIRMED"),
    BOOKING_FAILED(5, BOOKING, "FAILED");

    private final int position;
    private final Participant participant;
    private final String status;

    SagaStep(int position, Participant participant, String status) {
        this.position = position;
        this.participant = participant;
        this.status = status;
    }

    public int position() {
        return position;
    }

    public Participant participant() {
        return participant;
    }

    /** Status stored by the service, or {@code null} if it stored nothing. */
    public String status() {
        return status;
    }

    /** Whether the booking ends here, so only booking-service has something left to do. */
    boolean decidesTheOutcome() {
        return switch (this) {
            case SEATS_REJECTED, SEATS_TOO_LATE, SEATS_SOLD, SEATS_RELEASED, SEATS_EXPIRED -> true;
            default -> false;
        };
    }

    boolean closesTheSaga() {
        return this == BOOKING_CONFIRMED || this == BOOKING_FAILED;
    }
}
