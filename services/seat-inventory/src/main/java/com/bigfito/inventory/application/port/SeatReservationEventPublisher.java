package com.bigfito.inventory.application.port;

import com.bigfito.inventory.domain.SeatReservation;

/**
 * Outbound port that announces every status change of a seat reservation.
 */
public interface SeatReservationEventPublisher {

    void publish(SeatReservation reservation);
}
