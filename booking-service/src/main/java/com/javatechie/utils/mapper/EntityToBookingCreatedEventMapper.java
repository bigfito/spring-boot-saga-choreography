package com.javatechie.utils.mapper;

import com.javatechie.entity.Booking;
import com.javatechie.events.BookingCreatedEvent;

import java.util.List;

public final class EntityToBookingCreatedEventMapper {

    private EntityToBookingCreatedEventMapper() {
    }

    public static BookingCreatedEvent map(Booking booking) {
        return new BookingCreatedEvent(booking.getBookingCode(), booking.getUserId(), booking.getShowId(),
                List.copyOf(booking.getSeatIds()), booking.getAmount(), booking.getExpiresAt());
    }
}
