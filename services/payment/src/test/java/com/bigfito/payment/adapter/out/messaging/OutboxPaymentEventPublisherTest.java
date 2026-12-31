package com.bigfito.payment.adapter.out.messaging;

import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.messaging.outbox.OutboxPublisher;
import com.bigfito.payment.domain.Payment;
import com.bigfito.payment.domain.PaymentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static com.bigfito.messaging.kafka.SagaTopics.PAYMENT_EVENTS_TOPIC;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OutboxPaymentEventPublisherTest {

    @Mock
    private OutboxPublisher outboxPublisher;
    @InjectMocks
    private OutboxPaymentEventPublisher publisher;

    @ParameterizedTest(name = "{0} -> paid={1}")
    @CsvSource({"COMPLETED, true", "DECLINED, false"})
    @DisplayName("Publishes the payment outcome to the payment events topic with the booking id as key")
    void publishesPaymentOutcome(PaymentStatus status, boolean expectedPaid) {
        UUID bookingId = UUID.randomUUID();

        publisher.publish(new Payment(bookingId, 500, status));

        verify(outboxPublisher).publish(PAYMENT_EVENTS_TOPIC, bookingId.toString(),
                new BookingPaymentEvent(bookingId, expectedPaid, 500));
    }
}
