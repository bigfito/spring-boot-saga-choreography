package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.domain.SagaStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.bigfito.showcase.adapter.in.web.Ink.HALFTONE;
import static com.bigfito.showcase.adapter.in.web.Ink.NONE;
import static com.bigfito.showcase.adapter.in.web.Ink.SOLID;
import static com.bigfito.showcase.domain.SagaStep.BOOKING_CONFIRMED;
import static com.bigfito.showcase.domain.SagaStep.BOOKING_CREATED;
import static com.bigfito.showcase.domain.SagaStep.BOOKING_FAILED;
import static com.bigfito.showcase.domain.SagaStep.PAYMENT_COMPLETED;
import static com.bigfito.showcase.domain.SagaStep.PAYMENT_DECLINED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_LOCKED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_RELEASED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_SOLD;
import static org.assertj.core.api.Assertions.assertThat;

class InksTest {

    private static final List<SagaStep> LOCKED = List.of(BOOKING_CREATED, SEATS_LOCKED);

    @Test
    void provisionalStepsAreHalftone() {
        assertThat(Inks.after(LOCKED)).isEqualTo(new Inks(HALFTONE, HALFTONE, NONE));
    }

    @Test
    @DisplayName("A confirmed booking has the three inks")
    void confirmedBookingIsFull() {
        assertThat(Inks.after(List.of(BOOKING_CREATED, SEATS_LOCKED, PAYMENT_COMPLETED, SEATS_SOLD, BOOKING_CONFIRMED)))
                .isEqualTo(Inks.FULL);
    }

    @Test
    @DisplayName("The compensation removes every ink except the one of the booking")
    void compensationRemovesInks() {
        assertThat(Inks.after(List.of(BOOKING_CREATED, SEATS_LOCKED, PAYMENT_DECLINED, SEATS_RELEASED, BOOKING_FAILED)))
                .isEqualTo(new Inks(SOLID, NONE, NONE));
    }
}
