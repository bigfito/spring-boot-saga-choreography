package com.bigfito.booking.application;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.time.DurationMin;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * @param expiration time the saga has to confirm a booking before it fails
 */
@Validated
@ConfigurationProperties("app.booking")
public record BookingProperties(@NotNull @DurationMin(seconds = 1) Duration expiration) {
}
