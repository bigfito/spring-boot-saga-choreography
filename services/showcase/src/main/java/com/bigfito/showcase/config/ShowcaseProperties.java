package com.bigfito.showcase.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param paymentLimit        highest amount that payment-service approves, only used to explain it to the visitor
 * @param outcomeCheckInterval how often booking-service is asked for the outcome of the sagas that are about to end
 */
@Validated
@ConfigurationProperties("app.showcase")
public record ShowcaseProperties(@Positive long seatPrice,
                                 @Positive long paymentLimit,
                                 @NotNull Duration outcomeCheckInterval) {
}
