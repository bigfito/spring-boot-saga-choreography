package com.bigfito.inventory.application.port;

import com.bigfito.inventory.domain.Seat;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Outbound port for loading seats.
 * <p>
 * The methods for update must lock the seats ordered by {@code id}. Because every transaction locks them in the same
 * order, two concurrent bookings can wait for each other without ever deadlocking.
 */
public interface SeatRepository {

    /**
     * Locks and returns the requested seats of the show ordered by {@code id}.
     */
    List<Seat> findSeatsForUpdate(String showId, Collection<String> seatNumbers);

    /**
     * Locks and returns every seat held by the given bookings, ordered by {@code id}.
     */
    List<Seat> findSeatsOfBookingsForUpdate(Collection<UUID> bookingIds);

    /**
     * Locks and returns the seats of the shows that a booking bought before {@code soldBefore}, ordered by {@code id}.
     * The deadline of the booking must have passed too. The seats that the demo data loads as sold are left out
     * because their bookings never expire.
     */
    List<Seat> findSoldSeatsForUpdate(Collection<String> showIds, Instant soldBefore);

    /**
     * Returns every seat of the show ordered by {@code id}, without locking them: only for reading.
     */
    List<Seat> findByShowIdOrderById(String showId);
}
