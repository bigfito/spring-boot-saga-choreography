package com.bigfito.inventory.adapter.in.kafka;

import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.inventory.application.SeatInventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BookingPaymentEventListenerTest {

    @Mock
    private SeatInventoryService seatInventoryService;
    @InjectMocks
    private BookingPaymentEventListener listener;

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Delegates booking id and payment outcome to the service")
    void delegatesPaymentEvent(boolean paid) {
        listener.consume(new BookingPaymentEvent("b1", paid, 1000));

        verify(seatInventoryService).completeReservation("b1", paid);
    }

    @Test
    @DisplayName("Lets errors reach the shared Kafka error handler")
    void propagatesErrors() {
        var event = new BookingPaymentEvent("b1", true, 1000);
        var failure = new IllegalStateException("database error");
        doThrow(failure).when(seatInventoryService).completeReservation("b1", true);

        assertThatThrownBy(() -> listener.consume(event)).isSameAs(failure);
    }
}
