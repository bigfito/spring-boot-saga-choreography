package com.bigfito.showcase.application;

/**
 * booking-service did not answer or answered with an error.
 */
public class BookingUnavailableException extends RuntimeException {

    public BookingUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
