package com.bigfito.inventory.adapter.in.kafka;

import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.inventory.application.SeatInventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.bigfito.messaging.kafka.KafkaConstants.PAYMENT_EVENTS_TOPIC;
import static com.bigfito.messaging.kafka.KafkaConstants.SEAT_EVENT_GROUP;

/**
 * Receives the payment results. Errors propagate to the shared Kafka error handler.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BookingPaymentEventListener {

    private final SeatInventoryService seatInventoryService;

    @KafkaListener(topics = PAYMENT_EVENTS_TOPIC, groupId = SEAT_EVENT_GROUP)
    public void consume(@Payload @Valid BookingPaymentEvent event) {
        log.info("Received payment event for booking {} (paid: {})", event.bookingId(), event.paymentCompleted());
        seatInventoryService.handlePayment(event.bookingId(), event.paymentCompleted());
    }
}
