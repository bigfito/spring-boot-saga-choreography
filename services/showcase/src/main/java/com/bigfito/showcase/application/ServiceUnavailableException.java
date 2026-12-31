package com.bigfito.showcase.application;

import com.bigfito.showcase.domain.Participant;
import lombok.Getter;

/**
 * One of the services did not answer or answered with an error.
 */
@Getter
public class ServiceUnavailableException extends RuntimeException {

    private final Participant participant;

    public ServiceUnavailableException(Participant participant, String message, Throwable cause) {
        super(message, cause);
        this.participant = participant;
    }
}
