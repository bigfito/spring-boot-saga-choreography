package com.bigfito.payment.adapter.out.messaging;

import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.messaging.outbox.OutboxPublisher;
import com.bigfito.payment.application.port.PaymentEventPublisher;
import com.bigfito.payment.domain.Payment;
import com.bigfito.payment.domain.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.bigfito.messaging.kafka.SagaTopics.PAYMENT_EVENTS_TOPIC;

/**
 * Publishes payment outcomes to the transactional outbox.
 */
@Component
@RequiredArgsConstructor
public class OutboxPaymentEventPublisher implements PaymentEventPublisher {

    private final OutboxPublisher outboxPublisher;

    @Override
    public void publish(Payment payment) {
        boolean paid = payment.getStatus() == PaymentStatus.COMPLETED;
        outboxPublisher.publish(PAYMENT_EVENTS_TOPIC, payment.getBookingId().toString(),
                new BookingPaymentEvent(payment.getBookingId(), paid, payment.getAmount()));
    }
}
