package com.bigfito.messaging.outbox;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Event waiting to be sent to Kafka. The row is deleted once the broker acknowledges it, and kept with a
 * {@code failedAt} date if it can never be sent.
 */
@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank
    @Size(max = 255)
    private String topic;
    @NotBlank
    @Size(max = 255)
    private String messageKey;
    @NotBlank
    @Size(max = 255)
    private String eventType;
    @NotBlank
    private String payload;
    @NotNull
    private Instant createdAt;
    private Instant failedAt;

    protected OutboxEvent() {
    }

    OutboxEvent(String topic, String messageKey, String eventType, String payload) {
        this.topic = topic;
        this.messageKey = messageKey;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = Instant.now();
    }

    void markFailed() {
        this.failedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTopic() {
        return topic;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getFailedAt() {
        return failedAt;
    }
}
