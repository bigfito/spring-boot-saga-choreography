package com.bigfito.inventory.adapter.in.kafka;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.inventory.application.ReserveSeatsCommand;
import com.bigfito.inventory.application.SeatInventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.bigfito.messaging.kafka.KafkaConstants.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.KafkaConstants.SEAT_EVENT_GROUP;

/**
 * Receives the new bookings. Errors propagate to the shared Kafka error handler.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingCreatedEventListener {

    private final SeatInventoryService seatInventoryService;

    @KafkaListener(topics = MOVIE_BOOKING_EVENTS_TOPIC, groupId = SEAT_EVENT_GROUP)
    public void consume(@Payload @Valid BookingCreatedEvent event) {
        log.info("Received booking created event for booking {}", event.bookingId());
        seatInventoryService.handleBooking(new ReserveSeatsCommand(
                event.bookingId(), event.showId(), event.seatIds(), event.amount(), event.expiresAt()));
    }
}
