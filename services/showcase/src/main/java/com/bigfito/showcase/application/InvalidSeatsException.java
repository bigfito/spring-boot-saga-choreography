package com.bigfito.showcase.application;

/**
 * No seats were chosen, or some of them do not belong to the show.
 */
public class InvalidSeatsException extends RuntimeException {

    public InvalidSeatsException(Object value) {
        super("Seats %s are not valid".formatted(value));
    }
}
