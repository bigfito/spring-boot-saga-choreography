package com.bigfito.booking.adapter.out.messaging;

import com.bigfito.booking.domain.Booking;
import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.messaging.outbox.OutboxPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;

import static com.bigfito.messaging.kafka.SagaTopics.MOVIE_BOOKING_EVENTS_TOPIC;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxBookingEventPublisherTest {

    @Mock
    private OutboxPublisher outboxPublisher;
    @InjectMocks
    private OutboxBookingEventPublisher publisher;

    @Test
    @DisplayName("Publishes the BookingCreatedEvent to the movie booking topic with the booking id as key")
    void publishesBookingCreatedEvent() {
        Booking booking = new Booking("show-1", "user-1", List.of("B2", "A1"), 500, Duration.ofMinutes(2));

        publisher.publish(booking);

        verify(outboxPublisher).publish(MOVIE_BOOKING_EVENTS_TOPIC, booking.getBookingId().toString(),
                new BookingCreatedEvent(booking.getBookingId(), "user-1", "show-1", List.of("B2", "A1"),
                        500, booking.getExpiresAt()));
    }
}
