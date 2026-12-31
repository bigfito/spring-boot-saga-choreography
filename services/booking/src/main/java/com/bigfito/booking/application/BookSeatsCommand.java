package com.bigfito.booking.application;

import java.util.List;

/**
 * Command to request a new seat booking.
 */
public record BookSeatsCommand(String showId, List<String> seatIds, String userId, long amount) {
}
