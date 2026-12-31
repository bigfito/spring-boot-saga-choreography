package com.javatechie.listener;

import com.javatechie.events.BookingCreatedEvent;
import com.javatechie.service.SeatInventoryService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.javatechie.common.KafkaConfigProperties.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.javatechie.common.KafkaConfigProperties.SEAT_EVENT_GROUP;

/**
 * Receives the new bookings. Errors propagate to the shared Kafka error handler.
 */
@Component
@Slf4j
public class SeatInventoryListener {

    private final SeatInventoryService seatInventoryService;

    public SeatInventoryListener(SeatInventoryService seatInventoryService) {
        this.seatInventoryService = seatInventoryService;
    }

    @KafkaListener(topics = MOVIE_BOOKING_EVENTS_TOPIC, groupId = SEAT_EVENT_GROUP)
    public void consumeBookingEvents(@Payload @Valid BookingCreatedEvent event) {
        log.info("Received bookingCreated event for booking {}", event.bookingId());
        seatInventoryService.handleBooking(event);
    }
}
