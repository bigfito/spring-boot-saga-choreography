package com.bigfito.messaging.outbox;

import com.bigfito.events.BookingPaymentEvent;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {

    private static final String OWNER = "test-service";
    private static final String TOPIC = "topic";

    @Mock
    private OutboxRepository repository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final BookingPaymentEvent first = new BookingPaymentEvent("b1", true, 100);
    private final BookingPaymentEvent second = new BookingPaymentEvent("b2", false, 200);
    private OutboxRelay relay;

    @BeforeEach
    void setUp() {
        relay = new OutboxRelay(repository, kafkaTemplate, jsonMapper, OWNER);
    }

    @Test
    @DisplayName("Sends the events in order and deletes each one after it is acknowledged")
    void sendsInOrder() {
        OutboxEvent firstRow = row(first);
        OutboxEvent secondRow = row(second);
        when(repository.tryLock(OWNER)).thenReturn(true);
        when(repository.findTop100ByFailedAtIsNullOrderById()).thenReturn(List.of(firstRow, secondRow));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        relay.relayPendingEvents();

        InOrder order = inOrder(repository, kafkaTemplate);
        order.verify(kafkaTemplate).send(TOPIC, "b1", first);
        order.verify(repository).delete(firstRow);
        order.verify(kafkaTemplate).send(TOPIC, "b2", second);
        order.verify(repository).delete(secondRow);
    }

    @Test
    @DisplayName("Stops at the first failure and keeps the event, so the order is not broken")
    void stopsAtFirstFailure() {
        when(repository.tryLock(OWNER)).thenReturn(true);
        when(repository.findTop100ByFailedAtIsNullOrderById()).thenReturn(List.of(row(first), row(second)));
        when(kafkaTemplate.send(TOPIC, "b1", first))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        relay.relayPendingEvents();

        verify(kafkaTemplate, never()).send(TOPIC, "b2", second);
        verify(repository, never()).delete(any());
    }

    @Test
    @DisplayName("Sets aside an event that can never be sent and continues with the next one")
    void setsAsideAnEventThatCanNeverBeSent() {
        OutboxEvent tooLarge = row(first);
        OutboxEvent secondRow = row(second);
        when(repository.tryLock(OWNER)).thenReturn(true);
        when(repository.findTop100ByFailedAtIsNullOrderById()).thenReturn(List.of(tooLarge, secondRow));
        when(kafkaTemplate.send(TOPIC, "b1", first)).thenReturn(CompletableFuture.failedFuture(
                new KafkaException("Send failed", new RecordTooLargeException())));
        when(kafkaTemplate.send(TOPIC, "b2", second)).thenReturn(CompletableFuture.completedFuture(null));

        relay.relayPendingEvents();

        assertThat(tooLarge.getFailedAt()).isNotNull();
        verify(repository, never()).delete(tooLarge);
        verify(repository).delete(secondRow);
    }

    @Test
    @DisplayName("Does nothing while another instance is relaying")
    void skipsWhenAnotherInstanceHoldsTheLock() {
        when(repository.tryLock(OWNER)).thenReturn(false);

        relay.relayPendingEvents();

        verifyNoInteractions(kafkaTemplate);
    }

    private OutboxEvent row(BookingPaymentEvent event) {
        return new OutboxEvent(TOPIC, event.bookingId(), event.getClass().getName(),
                jsonMapper.writeValueAsString(event));
    }
}
