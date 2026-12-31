package com.bigfito.events;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Starts the saga. Published by booking-service when a booking is stored as PENDING.
 *
 * @param expiresAt deadline of the whole saga: seats not confirmed by then are released
 */
public record BookingCreatedEvent(@NotNull UUID bookingId,
                                  @NotBlank @Size(max = 64) String userId,
                                  @NotBlank @Size(max = 64) String showId,
                                  @NotEmpty List<@NotBlank @Size(max = 16) String> seatIds,
                                  @Positive long amount,
                                  @NotNull Instant expiresAt) {
}
