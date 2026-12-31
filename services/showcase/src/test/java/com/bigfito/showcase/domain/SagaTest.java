package com.bigfito.showcase.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static com.bigfito.showcase.domain.SagaStep.BOOKING_CREATED;
import static com.bigfito.showcase.domain.SagaStep.PAYMENT_COMPLETED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_EXPIRED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_LOCKED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_RELEASED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_SOLD;
import static org.assertj.core.api.Assertions.assertThat;

class SagaTest {

    private static final SagaMessage MESSAGE = new SagaMessage("a-topic", "an event");

    @Test
    @DisplayName("Steps that arrive out of order are stored in their position")
    void sortsSteps() {
        Saga saga = sagaWith(PAYMENT_COMPLETED, BOOKING_CREATED, SEATS_LOCKED);

        assertThat(saga.entries()).extracting(SagaEntry::step)
                .containsExactly(BOOKING_CREATED, SEATS_LOCKED, PAYMENT_COMPLETED);
    }

    @Test
    @DisplayName("A repeated event changes nothing")
    void ignoresRepeatedStep() {
        Saga saga = Saga.unknown("b-1").with(new SagaEntry(SEATS_LOCKED, MESSAGE));

        assertThat(saga.with(new SagaEntry(SEATS_LOCKED, new SagaMessage("a-topic", "again")))).isSameAs(saga);
    }

    @Test
    @DisplayName("The event of a step that was already known is added to it")
    void addsMissingMessage() {
        Saga saga = sagaWith(BOOKING_CREATED).with(new SagaEntry(BOOKING_CREATED, MESSAGE));

        assertThat(saga.entries()).containsExactly(new SagaEntry(BOOKING_CREATED, MESSAGE));
    }

    @Test
    @DisplayName("Another ending does not replace the one that already happened")
    void keepsFirstEnding() {
        Saga saga = sagaWith(SEATS_RELEASED);

        assertThat(saga.with(new SagaEntry(SEATS_EXPIRED, MESSAGE))).isSameAs(saga);
    }

    @ParameterizedTest
    @CsvSource({
            "SEATS_SOLD, BOOKING_CONFIRMED, CONFIRMED",
            "SEATS_RELEASED, BOOKING_FAILED, PAYMENT_DECLINED",
            "SEATS_REJECTED, BOOKING_FAILED, SEATS_UNAVAILABLE",
            "SEATS_EXPIRED, BOOKING_FAILED, EXPIRED",
            "SEATS_TOO_LATE, BOOKING_FAILED, EXPIRED"})
    void tellsHowItEnded(SagaStep decision, SagaStep closing, SagaOutcome expected) {
        Saga decided = sagaWith(BOOKING_CREATED, decision);
        assertThat(decided.isWaitingForBooking()).isTrue();
        assertThat(decided.outcome()).isEmpty();

        Saga closed = decided.with(new SagaEntry(closing, null));
        assertThat(closed.isWaitingForBooking()).isFalse();
        assertThat(closed.outcome()).contains(expected);
    }

    @Test
    void isNotWaitingForBookingBeforeTheDecision() {
        assertThat(sagaWith(BOOKING_CREATED, SEATS_LOCKED, PAYMENT_COMPLETED).isWaitingForBooking()).isFalse();
    }

    @Test
    void knowsTheLastStepOfEachService() {
        Saga saga = sagaWith(BOOKING_CREATED, SEATS_LOCKED, SEATS_SOLD);

        assertThat(saga.lastStepOf(Participant.INVENTORY)).contains(SEATS_SOLD);
        assertThat(saga.lastStepOf(Participant.PAYMENT)).isEmpty();
    }

    private static Saga sagaWith(SagaStep... steps) {
        Saga saga = Saga.unknown("b-1").withBooking("SHOW_101", List.of("A1"), 1000);
        for (SagaStep step : steps) {
            saga = saga.with(new SagaEntry(step, null));
        }
        return saga;
    }
}
