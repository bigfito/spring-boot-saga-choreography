package com.bigfito.showcase.domain;

/**
 * How a saga ended.
 */
public enum SagaOutcome {
    CONFIRMED,
    PAYMENT_DECLINED,
    SEATS_UNAVAILABLE,
    EXPIRED
}
