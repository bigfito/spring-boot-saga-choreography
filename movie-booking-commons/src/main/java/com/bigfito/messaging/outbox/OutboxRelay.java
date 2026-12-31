package com.bigfito.messaging.outbox;

import org.apache.kafka.common.errors.RecordTooLargeException;
import org.apache.kafka.common.errors.SerializationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.ClassUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.TimeUnit;

/**
 * Sends the stored events to Kafka, oldest first. An event may be sent twice if the service stops between
 * the send and the commit, so consumers must be idempotent.
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);
    private static final long SEND_TIMEOUT_SECONDS = 15;

    private final OutboxRepository repository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final String owner;

    public OutboxRelay(OutboxRepository repository, KafkaTemplate<String, Object> kafkaTemplate,
                       JsonMapper jsonMapper, @Value("${spring.application.name}") String owner) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.owner = owner;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval}")
    @Transactional
    public void relayPendingEvents() {
        if (!repository.tryLock(owner)) {
            return;
        }
        for (OutboxEvent event : repository.findTop100ByFailedAtIsNullOrderById()) {
            if (!relay(event)) {
                return; // Sending the next ones would break the order: retry from here in the next run.
            }
        }
    }

    /**
     * @return whether the next event can be sent
     */
    private boolean relay(OutboxEvent event) {
        try {
            send(event);
            repository.delete(event);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            if (canNeverBeSent(e)) {
                log.error("Outbox event {} for {} with key {} can never be sent, it needs review",
                        event.getId(), event.getTopic(), event.getMessageKey(), e);
                event.markFailed();
                return true;
            }
            log.warn("Outbox event {} could not be sent to {}, it will be retried", event.getId(), event.getTopic(), e);
            return false;
        }
    }

    private void send(OutboxEvent event) throws Exception {
        Object payload = jsonMapper.readValue(event.getPayload(),
                ClassUtils.forName(event.getEventType(), getClass().getClassLoader()));
        kafkaTemplate.send(event.getTopic(), event.getMessageKey(), payload)
                .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        log.debug("Outbox event {} sent to {} with key {}", event.getId(), event.getTopic(), event.getMessageKey());
    }

    /** Errors of the event itself: retrying them would block every later event. */
    private static boolean canNeverBeSent(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof RecordTooLargeException || cause instanceof SerializationException
                    || cause instanceof ClassNotFoundException || cause instanceof JacksonException) {
                return true;
            }
        }
        return false;
    }
}
