package com.bigfito.showcase.adapter.out.simulation;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.showcase.application.port.OutageSimulator;
import com.bigfito.showcase.domain.SagaEntry;
import com.bigfito.showcase.domain.SagaMessage;
import com.bigfito.showcase.domain.SagaStep;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static com.bigfito.messaging.kafka.SagaTopics.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;

/**
 * Writes the events that the services would publish. Nothing is sent to Kafka.
 */
@Component
public class PaymentOutageSimulator implements OutageSimulator {

    /** Same as {@code app.booking.expiration} in booking-service. */
    private static final Duration BOOKING_EXPIRATION = Duration.ofMinutes(2);

    @Override
    public List<SagaEntry> play(String bookingId, String showId, List<String> seatIds, long amount) {
        UUID id = UUID.fromString(bookingId);
        Instant expiresAt = Instant.now().plus(BOOKING_EXPIRATION).truncatedTo(ChronoUnit.MILLIS);
        var created = new BookingCreatedEvent(id, "showcase-visitor", showId, seatIds, amount, expiresAt);
        var locked = new SeatReservationEvent(id, SeatReservationStatus.LOCKED, amount, null);
        var released = new SeatReservationEvent(id, SeatReservationStatus.RELEASED, amount,
                FailureReason.BOOKING_EXPIRED);
        return List.of(
                new SagaEntry(SagaStep.BOOKING_CREATED, new SagaMessage(MOVIE_BOOKING_EVENTS_TOPIC, created)),
                new SagaEntry(SagaStep.SEATS_LOCKED, new SagaMessage(SEAT_RESERVED_TOPIC, locked)),
                new SagaEntry(SagaStep.PAYMENT_SILENT, null),
                new SagaEntry(SagaStep.SEATS_EXPIRED, new SagaMessage(SEAT_RESERVED_TOPIC, released)),
                new SagaEntry(SagaStep.BOOKING_FAILED, null));
    }
}
