package com.bigfito.showcase.application;

import com.bigfito.showcase.domain.Saga;

/**
 * Published inside this service every time something new is known about a saga.
 */
public record SagaChanged(Saga saga) {
}
