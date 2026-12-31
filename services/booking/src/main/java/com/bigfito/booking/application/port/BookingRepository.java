package com.bigfito.booking.application.port;

import com.bigfito.booking.domain.Booking;

import java.util.Optional;
import java.util.UUID;

/**
 * Outbound port for storing and finding bookings.
 */
public interface BookingRepository {

    Booking save(Booking booking);

    Optional<Booking> findById(UUID bookingId);
}
