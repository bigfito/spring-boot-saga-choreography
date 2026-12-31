package com.javatechie.listener;

import com.javatechie.events.SeatReservationEvent;
import com.javatechie.service.BookingService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.javatechie.common.KafkaConfigProperties.MOVIE_BOOKING_GROUP;
import static com.javatechie.common.KafkaConfigProperties.SEAT_RESERVED_TOPIC;

/**
 * Receives the outcome of each saga. Exceptions are not caught here: the shared error handler retries them or
 * moves the message to the dead letter topic.
 */
@Component
@Slf4j
public class MovieBookingListener {

    private final BookingService bookingService;

    public MovieBookingListener(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @KafkaListener(topics = SEAT_RESERVED_TOPIC, groupId = MOVIE_BOOKING_GROUP)
    public void consumeSeatReservationEvents(@Payload @Valid SeatReservationEvent event) {
        log.debug("Seat reservation event {} received for booking {}", event.status(), event.bookingId());
        bookingService.applySeatReservation(event);
    }
}
