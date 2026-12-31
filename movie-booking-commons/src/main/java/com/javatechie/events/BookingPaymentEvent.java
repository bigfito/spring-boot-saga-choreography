package com.javatechie.events;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Published by payment-service with the result of the charge.
 */
public record BookingPaymentEvent(@NotBlank @Size(max = 64) String bookingId,
                                  boolean paymentCompleted,
                                  @Positive long amount) {
}
