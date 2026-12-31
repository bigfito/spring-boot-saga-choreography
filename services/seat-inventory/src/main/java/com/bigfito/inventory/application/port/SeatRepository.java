package com.bigfito.inventory.application.port;

import com.bigfito.inventory.domain.Seat;

import java.util.Collection;
import java.util.List;

/**
 * Outbound port for loading seats to modify them.
 * <p>
 * Implementations must lock the seats ordered by {@code id}. Because every transaction locks them in the same order,
 * two concurrent bookings can wait for each other without ever deadlocking.
 */
public interface SeatRepository {

    /**
     * Locks and returns the requested seats of the show ordered by {@code id}.
     */
    List<Seat> findSeatsForUpdate(String showId, Collection<String> seatNumbers);

    /**
     * Locks and returns every seat held by the given bookings, ordered by {@code id}.
     */
    List<Seat> findSeatsOfBookingsForUpdate(Collection<String> bookingIds);
}
