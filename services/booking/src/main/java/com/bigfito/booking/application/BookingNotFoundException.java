package com.bigfito.booking.application;

import java.util.UUID;

public class BookingNotFoundException extends RuntimeException {

    public BookingNotFoundException(UUID reservationId) {
        super("There is no booking with reservation id " + reservationId);
    }
}
