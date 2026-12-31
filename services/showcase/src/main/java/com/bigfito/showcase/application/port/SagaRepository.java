package com.bigfito.showcase.application.port;

import com.bigfito.showcase.domain.Saga;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

public interface SagaRepository {

    Optional<Saga> findById(String bookingId);

    /** Sagas that a visitor follows and only need the answer of booking-service. */
    List<Saga> findFollowedWaitingForBooking();

    /** Changes a saga atomically, starting from {@link Saga#unknown} if it is new. */
    Saga update(String bookingId, UnaryOperator<Saga> change);
}
