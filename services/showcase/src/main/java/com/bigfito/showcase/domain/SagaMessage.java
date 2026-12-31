package com.bigfito.showcase.domain;

/**
 * Event that a service published after its step.
 */
public record SagaMessage(String topic, Object event) {
}
