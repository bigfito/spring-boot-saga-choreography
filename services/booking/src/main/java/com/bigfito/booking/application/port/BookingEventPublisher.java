package com.bigfito.booking.application.port;

import com.bigfito.booking.domain.Booking;

/**
 * Outbound port that publishes the event starting the booking saga.
 */
public interface BookingEventPublisher {

    void publish(Booking booking);
}
