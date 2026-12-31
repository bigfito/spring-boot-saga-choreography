package com.bigfito.inventory.application;

import java.time.Instant;
import java.util.List;

/**
 * Command to hold the requested seats of a booking.
 */
public record ReserveSeatsCommand(String bookingId, String showId, List<String> seatIds, long amount,
                                  Instant expiresAt) {
}
