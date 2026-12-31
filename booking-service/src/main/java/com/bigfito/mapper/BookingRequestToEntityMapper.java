package com.bigfito.mapper;

import com.bigfito.entity.Booking;
import com.bigfito.request.BookingRequest;

import java.time.Duration;

public final class BookingRequestToEntityMapper {

    private BookingRequestToEntityMapper() {
    }

    public static Booking map(BookingRequest request, Duration expiration) {
        return new Booking(request.showId(), request.userId(), request.seatIds(), request.amount(), expiration);
    }
}
