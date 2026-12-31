package com.bigfito.showcase.adapter.in.kafka;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.showcase.application.SagaService;
import com.bigfito.showcase.domain.SagaMessage;
import com.bigfito.showcase.domain.SagaStep;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import static com.bigfito.messaging.kafka.SagaTopics.MOVIE_BOOKING_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.PAYMENT_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.SagaTopics.SEAT_RESERVED_TOPIC;

/**
 * Listens to the three topics of the saga. It never publishes: the services do not know that it exists.
 */
@Component
@RequiredArgsConstructor
public class SagaEventsListener {

    private final SagaService sagaService;

    @KafkaListener(topics = MOVIE_BOOKING_EVENTS_TOPIC)
    public void onBookingCreated(BookingCreatedEvent event) {
        sagaService.bookingCreated(event.bookingId().toString(), event.showId(), event.seatIds(), event.amount(),
                new SagaMessage(MOVIE_BOOKING_EVENTS_TOPIC, event));
    }

    @KafkaListener(topics = SEAT_RESERVED_TOPIC)
    public void onSeatReservation(SeatReservationEvent event) {
        sagaService.stepTaken(event.bookingId().toString(), stepOf(event), new SagaMessage(SEAT_RESERVED_TOPIC, event));
    }

    @KafkaListener(topics = PAYMENT_EVENTS_TOPIC)
    public void onPayment(BookingPaymentEvent event) {
        SagaStep step = event.paymentCompleted() ? SagaStep.PAYMENT_COMPLETED : SagaStep.PAYMENT_DECLINED;
        sagaService.stepTaken(event.bookingId().toString(), step, new SagaMessage(PAYMENT_EVENTS_TOPIC, event));
    }

    private static SagaStep stepOf(SeatReservationEvent event) {
        boolean expired = event.reason() == FailureReason.BOOKING_EXPIRED;
        return switch (event.status()) {
            case LOCKED -> SagaStep.SEATS_LOCKED;
            case REJECTED -> expired ? SagaStep.SEATS_TOO_LATE : SagaStep.SEATS_REJECTED;
            case CONFIRMED -> SagaStep.SEATS_SOLD;
            case RELEASED -> expired ? SagaStep.SEATS_EXPIRED : SagaStep.SEATS_RELEASED;
        };
    }
}
