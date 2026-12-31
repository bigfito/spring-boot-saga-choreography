package com.bigfito.showcase.application;

/**
 * The show is not in the repertoire.
 */
public class ShowNotFoundException extends RuntimeException {

    public ShowNotFoundException(Object value) {
        super("Show %s does not exist".formatted(value));
    }
}
