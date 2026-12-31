package com.bigfito.payment.adapter.in.kafka;

import com.bigfito.events.SeatReservationEvent;
import com.bigfito.payment.application.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.bigfito.messaging.kafka.KafkaConstants.PAYMENT_EVENT_GROUP;
import static com.bigfito.messaging.kafka.KafkaConstants.SEAT_RESERVED_TOPIC;

/**
 * Reacts to the seat reservations. Errors are not caught here: the shared Kafka error handler retries the message
 * or moves it to the dead letter topic.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SeatReservationEventListener {

    private final PaymentService paymentService;

    @KafkaListener(topics = SEAT_RESERVED_TOPIC, groupId = PAYMENT_EVENT_GROUP)
    public void consume(@Payload @Valid SeatReservationEvent event) {
        log.info("Received seat reservation {} for booking {}", event.status(), event.bookingId());
        switch (event.status()) {
            case LOCKED -> paymentService.charge(event.bookingId(), event.amount());
            case RELEASED -> paymentService.cancel(event.bookingId(), event.amount());
            case CONFIRMED, REJECTED -> log.debug("Nothing to pay or refund for booking {}", event.bookingId());
        }
    }
}
