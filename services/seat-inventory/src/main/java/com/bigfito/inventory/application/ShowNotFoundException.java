package com.bigfito.inventory.application;

/**
 * The show has no seats in the inventory.
 */
public class ShowNotFoundException extends RuntimeException {

    public ShowNotFoundException(String showId) {
        super("Show %s does not exist".formatted(showId));
    }
}
