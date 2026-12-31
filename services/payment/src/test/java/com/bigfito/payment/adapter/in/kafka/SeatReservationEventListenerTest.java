package com.bigfito.payment.adapter.in.kafka;

import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.payment.application.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SeatReservationEventListenerTest {

    private static final UUID BOOKING_ID = UUID.randomUUID();

    @Mock
    private PaymentService paymentService;
    @InjectMocks
    private SeatReservationEventListener listener;

    @Test
    @DisplayName("LOCKED delegates the booking id and amount to charge")
    void delegatesLockedToCharge() {
        listener.consume(event(SeatReservationStatus.LOCKED));

        verify(paymentService).charge(BOOKING_ID, 500);
    }

    @Test
    @DisplayName("RELEASED delegates the booking id and amount to cancel")
    void delegatesReleasedToCancel() {
        listener.consume(new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.RELEASED, 500,
                FailureReason.BOOKING_EXPIRED));

        verify(paymentService).cancel(BOOKING_ID, 500);
    }

    @ParameterizedTest
    @EnumSource(names = {"CONFIRMED", "REJECTED"})
    @DisplayName("Ignores the statuses that do not need a payment")
    void ignoresStatusesWithoutPayment(SeatReservationStatus status) {
        listener.consume(event(status));

        verifyNoInteractions(paymentService);
    }

    @Test
    @DisplayName("Lets the errors reach the shared error handler")
    void propagatesErrors() {
        SeatReservationEvent event = event(SeatReservationStatus.LOCKED);
        var failure = new IllegalStateException("database error");
        doThrow(failure).when(paymentService).charge(BOOKING_ID, 500);

        assertThatThrownBy(() -> listener.consume(event)).isSameAs(failure);
    }

    private static SeatReservationEvent event(SeatReservationStatus status) {
        return new SeatReservationEvent(BOOKING_ID, status, 500, null);
    }
}
