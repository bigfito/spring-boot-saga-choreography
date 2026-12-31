package com.bigfito.inventory.application.port;

import com.bigfito.inventory.domain.SeatReservation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Outbound port for storing and locking seat reservations.
 * <p>
 * The status of a reservation can only be trusted while its row is locked. Because Hibernate does not refresh an
 * entity that the transaction already loaded, {@link #findForUpdate(String)} and
 * {@link #findExpiredForUpdate(Instant, int)} must be the first read of the reservation in their transaction: do not
 * load the reservation unlocked before calling them.
 */
public interface SeatReservationRepository {

    boolean existsById(String bookingId);

    SeatReservation save(SeatReservation reservation);

    /**
     * Waits for any other transaction that is changing the reservation and returns its latest status. Must be the
     * first read of the reservation in its transaction.
     */
    Optional<SeatReservation> findForUpdate(String bookingId);

    /**
     * Locks up to {@code batchSize} expired {@code LOCKED} reservations, skipping the ones another transaction (a
     * payment event or another instance of the expiry job) is changing. Must be the first read of those reservations
     * in its transaction.
     */
    List<SeatReservation> findExpiredForUpdate(Instant now, int batchSize);
}
