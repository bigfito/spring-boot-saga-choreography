package com.bigfito.booking.adapter.out.messaging;

import com.bigfito.booking.application.port.BookingEventPublisher;
import com.bigfito.booking.domain.Booking;
import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.messaging.outbox.OutboxPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.bigfito.messaging.kafka.SagaTopics.MOVIE_BOOKING_EVENTS_TOPIC;

/**
 * Publishes newly created bookings to the transactional outbox to start the saga.
 */
@Component
@RequiredArgsConstructor
public class OutboxBookingEventPublisher implements BookingEventPublisher {

    private final OutboxPublisher outboxPublisher;

    @Override
    public void publish(Booking booking) {
        outboxPublisher.publish(MOVIE_BOOKING_EVENTS_TOPIC, booking.getBookingId().toString(),
                new BookingCreatedEvent(booking.getBookingId(), booking.getUserId(), booking.getShowId(),
                        List.copyOf(booking.getSeatNumbers()), booking.getAmount(), booking.getExpiresAt()));
    }
}
