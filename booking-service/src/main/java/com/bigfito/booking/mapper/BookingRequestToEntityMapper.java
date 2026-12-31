package com.bigfito.booking.mapper;

import com.bigfito.booking.dto.BookingRequest;
import com.bigfito.booking.entity.Booking;

import java.time.Duration;

public final class BookingRequestToEntityMapper {

    private BookingRequestToEntityMapper() {
    }

    public static Booking map(BookingRequest request, Duration expiration) {
        return new Booking(request.showId(), request.userId(), request.seatIds(), request.amount(), expiration);
    }
}
