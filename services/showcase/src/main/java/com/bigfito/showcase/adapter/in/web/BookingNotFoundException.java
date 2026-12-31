package com.bigfito.showcase.adapter.in.web;

/**
 * The booking does not exist, or this service was not running when it was made.
 */
class BookingNotFoundException extends RuntimeException {

    BookingNotFoundException(String bookingId) {
        super("The saga of booking %s is not known".formatted(bookingId));
    }
}
