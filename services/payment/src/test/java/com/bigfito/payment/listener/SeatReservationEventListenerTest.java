package com.bigfito.payment.listener;

import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.payment.service.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class SeatReservationEventListenerTest {

    @Mock
    private PaymentService paymentService;
    @InjectMocks
    private SeatReservationEventListener listener;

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
        doThrow(failure).when(paymentService).charge(event);

        assertThatThrownBy(() -> listener.consume(event)).isSameAs(failure);
    }

    private static SeatReservationEvent event(SeatReservationStatus status) {
        return new SeatReservationEvent("b1", status, 500, null);
    }
}
