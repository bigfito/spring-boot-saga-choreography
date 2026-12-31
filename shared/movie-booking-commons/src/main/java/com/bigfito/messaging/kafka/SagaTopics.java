package com.bigfito.messaging.kafka;

/**
 * Topics of the saga. Each service sets its own consumer group in its {@code application.yml}.
 */
public final class SagaTopics {

    public static final String MOVIE_BOOKING_EVENTS_TOPIC = "movie-booking-events";
    public static final String SEAT_RESERVED_TOPIC = "seat-reserved-topic";
    public static final String PAYMENT_EVENTS_TOPIC = "payment-events";

    /** Suffix of the topics that keep the messages no consumer could process. */
    public static final String DEAD_LETTER_SUFFIX = "-dlt";

    private SagaTopics() {
    }
}
