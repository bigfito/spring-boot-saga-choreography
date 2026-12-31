package com.bigfito.inventory.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Command to hold the requested seats of a booking.
 */
public record ReserveSeatsCommand(UUID bookingId, String showId, List<String> seatNumbers, long amount,
                                  Instant expiresAt) {
}
