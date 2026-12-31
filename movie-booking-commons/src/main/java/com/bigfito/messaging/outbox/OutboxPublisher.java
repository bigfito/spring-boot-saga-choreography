package com.bigfito.messaging.outbox;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/**
 * Stores events in the same transaction as the business change, so both are saved or neither is.
 * {@link OutboxRelay} sends them to Kafka afterwards.
 */
@Component
public class OutboxPublisher {

    private final OutboxRepository repository;
    private final JsonMapper jsonMapper;

    public OutboxPublisher(OutboxRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    /**
     * @param key message key: events with the same key are delivered in the order they were published
     * @throws org.springframework.transaction.IllegalTransactionStateException if there is no active transaction
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String topic, String key, Object event) {
        String payload = jsonMapper.writeValueAsString(event);
        repository.save(new OutboxEvent(topic, key, event.getClass().getName(), payload));
    }
}
