package com.bigfito.booking.mapper;

import com.bigfito.booking.dto.BookingResponse;
import com.bigfito.booking.entity.Booking;

public final class EntityToBookingResponseMapper {

    private EntityToBookingResponseMapper() {
    }

    public static BookingResponse map(Booking booking) {
        var reason = booking.getFailureReason();
        return new BookingResponse(booking.getBookingCode(), booking.getStatus().name(),
                reason == null ? null : reason.name());
    }
}
