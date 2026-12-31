package com.bigfito.showcase.application.port;

import com.bigfito.showcase.application.BookingOutcome;

import java.util.List;

/**
 * API of booking-service. Its methods throw
 * {@link com.bigfito.showcase.application.ServiceUnavailableException} if it does not answer.
 */
public interface BookingGateway {

    /** @return id of the new booking, which starts its saga */
    String book(String showId, List<String> seatIds, long amount);

    BookingOutcome outcomeOf(String bookingId);
}
