package com.bigfito.booking.mapper;

import com.bigfito.booking.entity.Booking;
import com.bigfito.events.BookingCreatedEvent;

import java.util.List;

public final class EntityToBookingCreatedEventMapper {

    private EntityToBookingCreatedEventMapper() {
    }

    public static BookingCreatedEvent map(Booking booking) {
        return new BookingCreatedEvent(booking.getBookingCode(), booking.getUserId(), booking.getShowId(),
                List.copyOf(booking.getSeatIds()), booking.getAmount(), booking.getExpiresAt());
    }
}
