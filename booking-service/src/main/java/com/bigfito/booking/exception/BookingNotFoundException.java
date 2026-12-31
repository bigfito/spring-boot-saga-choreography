package com.bigfito.booking.exception;

public class BookingNotFoundException extends RuntimeException {

    public BookingNotFoundException(String reservationId) {
        super("There is no booking with reservation id " + reservationId);
    }
}
