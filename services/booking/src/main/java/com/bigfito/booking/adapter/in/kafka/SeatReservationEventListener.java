package com.bigfito.booking.adapter.in.kafka;

import com.bigfito.booking.application.BookingService;
import com.bigfito.booking.domain.BookingFailureReason;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.bigfito.messaging.kafka.KafkaConstants.MOVIE_BOOKING_GROUP;
import static com.bigfito.messaging.kafka.KafkaConstants.SEAT_RESERVED_TOPIC;

/**
 * Receives the outcome of each saga. Exceptions are not caught here: the shared error handler retries them or
 * moves the message to the dead letter topic.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SeatReservationEventListener {

    private final BookingService bookingService;

    @KafkaListener(topics = SEAT_RESERVED_TOPIC, groupId = MOVIE_BOOKING_GROUP)
    public void consume(@Payload @Valid SeatReservationEvent event) {
        log.debug("Seat reservation event {} received for booking {}", event.status(), event.bookingId());
        switch (event.status()) {
            case LOCKED -> log.debug("Seats of booking {} are held, waiting for the payment", event.bookingId());
            case CONFIRMED -> bookingService.confirmBooking(event.bookingId());
            case REJECTED, RELEASED -> bookingService.failBooking(event.bookingId(), toDomainReason(event.reason()));
        }
    }

    static BookingFailureReason toDomainReason(FailureReason reason) {
        return switch (reason) {
            case SEATS_UNAVAILABLE -> BookingFailureReason.SEATS_UNAVAILABLE;
            case PAYMENT_DECLINED -> BookingFailureReason.PAYMENT_DECLINED;
            case BOOKING_EXPIRED -> BookingFailureReason.BOOKING_EXPIRED;
        };
    }
}
