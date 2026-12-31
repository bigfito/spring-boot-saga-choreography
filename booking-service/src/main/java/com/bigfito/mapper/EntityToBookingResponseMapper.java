package com.bigfito.mapper;

import com.bigfito.entity.Booking;
import com.bigfito.response.BookingResponse;

public final class EntityToBookingResponseMapper {

    private EntityToBookingResponseMapper() {
    }

    public static BookingResponse map(Booking booking) {
        var reason = booking.getFailureReason();
        return new BookingResponse(booking.getBookingCode(), booking.getStatus().name(),
                reason == null ? null : reason.name());
    }
}
