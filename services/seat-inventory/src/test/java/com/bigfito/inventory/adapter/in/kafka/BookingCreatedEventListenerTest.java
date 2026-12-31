package com.bigfito.inventory.adapter.in.kafka;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.inventory.application.ReserveSeatsCommand;
import com.bigfito.inventory.application.SeatInventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BookingCreatedEventListenerTest {

    private static final UUID BOOKING_ID = UUID.randomUUID();

    @Mock
    private SeatInventoryService seatInventoryService;
    @InjectMocks
    private BookingCreatedEventListener listener;

    @Test
    @DisplayName("Translates BookingCreatedEvent into ReserveSeatsCommand")
    void translatesEventToCommand() {
        Instant expiresAt = Instant.parse("2026-12-31T20:00:00Z");
        var event = new BookingCreatedEvent(BOOKING_ID, "user-1", "show-1", List.of("A1", "A2"), 1000, expiresAt);

        listener.consume(event);

        verify(seatInventoryService).holdSeats(
                new ReserveSeatsCommand(BOOKING_ID, "show-1", List.of("A1", "A2"), 1000, expiresAt));
    }

    @Test
    @DisplayName("Lets errors reach the shared Kafka error handler")
    void propagatesErrors() {
        var event = new BookingCreatedEvent(BOOKING_ID, "user-1", "show-1", List.of("A1"), 1000, Instant.now());
        var failure = new IllegalStateException("database error");
        doThrow(failure).when(seatInventoryService).holdSeats(any());

        assertThatThrownBy(() -> listener.consume(event)).isSameAs(failure);
    }
}
