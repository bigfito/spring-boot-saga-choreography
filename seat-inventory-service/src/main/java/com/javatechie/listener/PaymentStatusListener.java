package com.javatechie.listener;

import com.javatechie.events.BookingPaymentEvent;
import com.javatechie.service.SeatInventoryService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import static com.javatechie.common.KafkaConfigProperties.PAYMENT_EVENTS_TOPIC;
import static com.javatechie.common.KafkaConfigProperties.SEAT_EVENT_GROUP;

/**
 * Receives the payment results. Errors propagate to the shared Kafka error handler.
 */
@Component
@Slf4j
public class PaymentStatusListener {

    private final SeatInventoryService seatInventoryService;

    public PaymentStatusListener(SeatInventoryService seatInventoryService) {
        this.seatInventoryService = seatInventoryService;
    }

    @KafkaListener(topics = PAYMENT_EVENTS_TOPIC, groupId = SEAT_EVENT_GROUP)
    public void consumePaymentStatusEvents(@Payload @Valid BookingPaymentEvent event) {
        log.info("Received payment event for booking {} (paid: {})", event.bookingId(), event.paymentCompleted());
        seatInventoryService.handlePayment(event);
    }
}
