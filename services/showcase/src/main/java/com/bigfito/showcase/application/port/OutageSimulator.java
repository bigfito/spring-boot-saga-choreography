package com.bigfito.showcase.application.port;

import com.bigfito.showcase.domain.SagaEntry;

import java.util.List;

/**
 * Tells what happens when payment-service is down, without stopping it for the other visitors.
 */
public interface OutageSimulator {

    List<SagaEntry> play(String bookingId, String showId, List<String> seatIds, long amount);
}
