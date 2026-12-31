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
import java.util.UUID;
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
    private static final UUID FIRST_ID = UUID.randomUUID();
    private static final UUID SECOND_ID = UUID.randomUUID();

    @Mock
    private OutboxRepository repository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final BookingPaymentEvent first = new BookingPaymentEvent(FIRST_ID, true, 100);
    private final BookingPaymentEvent second = new BookingPaymentEvent(SECOND_ID, false, 200);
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
        order.verify(kafkaTemplate).send(TOPIC, FIRST_ID.toString(), first);
        order.verify(repository).delete(firstRow);
        order.verify(kafkaTemplate).send(TOPIC, SECOND_ID.toString(), second);
        order.verify(repository).delete(secondRow);
    }

    @Test
    @DisplayName("Stops at the first failure and keeps the event, so the order is not broken")
    void stopsAtFirstFailure() {
        when(repository.tryLock(OWNER)).thenReturn(true);
        when(repository.findTop100ByFailedAtIsNullOrderById()).thenReturn(List.of(row(first), row(second)));
        when(kafkaTemplate.send(TOPIC, FIRST_ID.toString(), first))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        relay.relayPendingEvents();

        verify(kafkaTemplate, never()).send(TOPIC, SECOND_ID.toString(), second);
        verify(repository, never()).delete(any());
    }

    @Test
    @DisplayName("Sets aside an event that can never be sent and continues with the next one")
    void setsAsideAnEventThatCanNeverBeSent() {
        OutboxEvent tooLarge = row(first);
        OutboxEvent secondRow = row(second);
        when(repository.tryLock(OWNER)).thenReturn(true);
        when(repository.findTop100ByFailedAtIsNullOrderById()).thenReturn(List.of(tooLarge, secondRow));
        when(kafkaTemplate.send(TOPIC, FIRST_ID.toString(), first)).thenReturn(CompletableFuture.failedFuture(
                new KafkaException("Send failed", new RecordTooLargeException())));
        when(kafkaTemplate.send(TOPIC, SECOND_ID.toString(), second)).thenReturn(CompletableFuture.completedFuture(null));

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
        return new OutboxEvent(TOPIC, event.bookingId().toString(), event.getClass().getName(),
                jsonMapper.writeValueAsString(event));
    }
}
