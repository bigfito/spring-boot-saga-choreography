package com.bigfito.events;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/**
 * Published by payment-service with the result of the charge.
 */
public record BookingPaymentEvent(@NotNull UUID bookingId,
                                  boolean paymentCompleted,
                                  @Positive long amount) {
}
