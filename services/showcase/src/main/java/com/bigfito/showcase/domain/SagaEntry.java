package com.bigfito.showcase.domain;

/**
 * A step of a saga that already happened.
 *
 * @param message {@code null} if the step published nothing or the event has not arrived yet
 */
public record SagaEntry(SagaStep step, SagaMessage message) {
}
