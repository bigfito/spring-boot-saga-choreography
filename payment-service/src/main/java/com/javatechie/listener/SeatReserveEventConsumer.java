package com.javatechie.listener;

import com.javatechie.events.SeatReservationEvent;
import com.javatechie.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.javatechie.common.KafkaConfigProperties.PAYMENT_EVENT_GROUP;
import static com.javatechie.common.KafkaConfigProperties.SEAT_RESERVED_TOPIC;

/**
 * Reacts to the seat reservations. Errors are not caught here: the shared Kafka error handler retries the message
 * or moves it to the dead letter topic.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeatReserveEventConsumer {

    private final PaymentService paymentService;

    @KafkaListener(topics = SEAT_RESERVED_TOPIC, groupId = PAYMENT_EVENT_GROUP)
    public void consume(@Payload @Valid SeatReservationEvent event) {
        log.info("Received seat reservation {} for booking {}", event.status(), event.bookingId());
        switch (event.status()) {
            case LOCKED -> paymentService.charge(event);
            case RELEASED -> paymentService.cancel(event);
            case CONFIRMED, REJECTED -> log.debug("Nothing to pay or refund for booking {}", event.bookingId());
        }
    }
}
