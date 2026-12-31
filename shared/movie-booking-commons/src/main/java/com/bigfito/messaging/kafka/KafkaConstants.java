package com.bigfito.messaging.kafka;

/**
 * Topic names, dead letter suffix and consumer group ids shared across the saga.
 */
public final class KafkaConstants {

    public static final String MOVIE_BOOKING_EVENTS_TOPIC = "movie-booking-events";
    public static final String SEAT_RESERVED_TOPIC = "seat-reserved-topic";
    public static final String PAYMENT_EVENTS_TOPIC = "payment-events";

    /** Suffix of the topics that keep the messages no consumer could process. */
    public static final String DEAD_LETTER_SUFFIX = "-dlt";

    public static final String MOVIE_BOOKING_GROUP = "movie-booking-group";
    public static final String SEAT_EVENT_GROUP = "seat-event-group";
    public static final String PAYMENT_EVENT_GROUP = "payment-event-group";

    private KafkaConstants() {
    }
}
