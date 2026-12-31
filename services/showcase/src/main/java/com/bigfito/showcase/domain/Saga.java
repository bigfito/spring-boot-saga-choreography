package com.bigfito.showcase.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * What is known about the saga of a booking. It never changes: every update returns a new one.
 *
 * @param showId   {@code null} until the booking is known, because events can arrive before it
 * @param followed whether a visitor is interested in it
 */
public record Saga(String bookingId, String showId, List<String> seatIds, long amount, boolean simulated,
                   boolean followed, List<SagaEntry> entries) {

    public Saga {
        seatIds = List.copyOf(seatIds);
        entries = List.copyOf(entries);
    }

    public static Saga unknown(String bookingId) {
        return new Saga(bookingId, null, List.of(), 0, false, false, List.of());
    }

    public static Saga simulated(String bookingId, String showId, List<String> seatIds, long amount,
                                 List<SagaEntry> entries) {
        return new Saga(bookingId, showId, seatIds, amount, true, true, entries);
    }

    public Saga withBooking(String showId, List<String> seatIds, long amount) {
        return new Saga(bookingId, showId, seatIds, amount, simulated, followed, entries);
    }

    public Saga follow() {
        return followed ? this : new Saga(bookingId, showId, seatIds, amount, simulated, true, entries);
    }

    /**
     * Adds a step in its position. Kafka can deliver an event twice, so a repeated position is ignored, except to
     * add the message that was missing.
     */
    public Saga with(SagaEntry entry) {
        Optional<SagaEntry> known = entries.stream()
                .filter(e -> e.step().position() == entry.step().position()).findFirst();
        if (known.isPresent() && (known.get().step() != entry.step() || known.get().message() != null)) {
            return this;
        }
        List<SagaEntry> updated = new ArrayList<>(entries);
        known.ifPresent(updated::remove);
        updated.add(entry);
        updated.sort(Comparator.comparingInt(e -> e.step().position()));
        return new Saga(bookingId, showId, seatIds, amount, simulated, followed, updated);
    }

    public boolean isKnown() {
        return showId != null;
    }

    public boolean isFinished() {
        return entries.stream().anyMatch(entry -> entry.step().closesTheSaga());
    }

    /** Whether the inventory already decided and only the answer of booking-service is missing. */
    public boolean isWaitingForBooking() {
        return !isFinished() && entries.stream().anyMatch(entry -> entry.step().decidesTheOutcome());
    }

    public boolean includes(SagaStep step) {
        return entries.stream().anyMatch(entry -> entry.step() == step);
    }

    /** Last step of a service, if it took part. */
    public Optional<SagaStep> lastStepOf(Participant participant) {
        return entries.stream().map(SagaEntry::step).filter(step -> step.participant() == participant)
                .reduce((first, second) -> second);
    }

    /** @return empty while the saga is running */
    public Optional<SagaOutcome> outcome() {
        if (!isFinished()) {
            return Optional.empty();
        }
        if (includes(SagaStep.BOOKING_CONFIRMED)) {
            return Optional.of(SagaOutcome.CONFIRMED);
        }
        if (includes(SagaStep.SEATS_REJECTED)) {
            return Optional.of(SagaOutcome.SEATS_UNAVAILABLE);
        }
        return Optional.of(includes(SagaStep.SEATS_RELEASED) ? SagaOutcome.PAYMENT_DECLINED : SagaOutcome.EXPIRED);
    }
}
