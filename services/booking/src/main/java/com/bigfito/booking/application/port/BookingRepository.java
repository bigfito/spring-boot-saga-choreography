package com.bigfito.booking.application.port;

import com.bigfito.booking.domain.Booking;

import java.util.Optional;

/**
 * Outbound port for storing and finding bookings.
 */
public interface BookingRepository {

    Booking save(Booking booking);

    Optional<Booking> findByBookingCode(String bookingCode);
}
