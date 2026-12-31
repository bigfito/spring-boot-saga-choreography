package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.domain.Participant;
import com.bigfito.showcase.domain.Saga;
import com.bigfito.showcase.domain.SagaEntry;
import com.bigfito.showcase.domain.SagaOutcome;
import com.bigfito.showcase.domain.SagaStep;
import com.bigfito.showcase.domain.Show;

import java.text.ListFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A saga as the page shows it at one of its steps.
 *
 * @param step      step on screen, starting at 1
 * @param available steps that already happened
 */
public record SagaView(Saga saga, Show show, int step, int available) {

    /**
     * A step inside the strip of its service.
     *
     * @param hop event that woke up the next service, or {@code null} if there is no next step on screen
     */
    public record Frame(SagaStep step, int column, boolean current, Hop hop) {

        public String participant() {
            return css(step.participant());
        }

        public boolean undoes() {
            return step == SagaStep.SEATS_RELEASED || step == SagaStep.SEATS_EXPIRED;
        }
    }

    /**
     * Line between two strips.
     *
     * @param event {@code null} if the next service acted without being called
     * @param gap   0 between booking and inventory, 1 between inventory and payment
     */
    public record Hop(String event, boolean down, int gap) {
    }

    /**
     * @param key    text that explains it
     * @param status {@code null} if it stored nothing
     */
    public record Stored(String key, String status) {
    }

    static SagaView of(Saga saga, Show show, int step) {
        int available = saga.entries().size();
        return new SagaView(saga, show, Math.clamp(step, 1, available), available);
    }

    public List<Frame> frames() {
        List<Frame> frames = new ArrayList<>();
        for (int i = 0; i < step; i++) {
            Hop hop = i + 1 < step ? hopBetween(saga.entries().get(i), saga.entries().get(i + 1)) : null;
            frames.add(new Frame(saga.entries().get(i).step(), i, i + 1 == step, hop));
        }
        return frames;
    }

    public SagaEntry current() {
        return saga.entries().get(step - 1);
    }

    public boolean hasNext() {
        return step < available;
    }

    public boolean atTheEnd() {
        return saga.isFinished() && !hasNext();
    }

    public TicketView ticket() {
        List<SagaStep> taken = saga.entries().stream().limit(step).map(SagaEntry::step).toList();
        String stamp = switch (taken.getLast()) {
            case BOOKING_CONFIRMED -> "confirmed";
            case BOOKING_FAILED -> "failed";
            default -> "pending";
        };
        return new TicketView(show, saga.seatIds(), saga.amount(), Inks.after(taken), stamp);
    }

    /** Seats as a sentence: "A1, A2 y A5". */
    public String seatNames() {
        return ListFormat.getInstance(Locale.of("es"), ListFormat.Type.STANDARD, ListFormat.Style.FULL)
                .format(saga.seatIds());
    }

    /** What a service stored in the end. */
    public Stored storedBy(Participant participant) {
        boolean refunded = participant == Participant.PAYMENT && saga.includes(SagaStep.PAYMENT_COMPLETED)
                && saga.outcome().filter(SagaOutcome.EXPIRED::equals).isPresent();
        if (refunded) {
            return new Stored("REFUNDED", "REFUNDED");
        }
        return saga.lastStepOf(participant).map(last -> new Stored(last.name(), last.status()))
                .orElse(new Stored("NOTHING", null));
    }

    public static String css(Participant participant) {
        return participant.name().toLowerCase(Locale.ROOT);
    }

    private static Hop hopBetween(SagaEntry from, SagaEntry to) {
        Participant source = from.step().participant();
        Participant target = to.step().participant();
        if (source == target) {
            return null;
        }
        String event = from.message() == null ? null : from.message().event().getClass().getSimpleName();
        boolean betweenBookingAndInventory = source == Participant.BOOKING || target == Participant.BOOKING;
        return new Hop(event, target.ordinal() > source.ordinal(), betweenBookingAndInventory ? 0 : 1);
    }
}
