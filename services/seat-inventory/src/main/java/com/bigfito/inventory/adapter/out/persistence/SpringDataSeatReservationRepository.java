package com.bigfito.inventory.adapter.out.persistence;

import com.bigfito.inventory.application.port.SeatReservationRepository;
import com.bigfito.inventory.domain.SeatReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The status of a reservation can only be trusted while its row is locked. Hibernate does not refresh an entity that
 * the transaction already loaded, so these queries must be the first read of the reservation in their transaction:
 * do not call {@code findById} before them.
 */
public interface SpringDataSeatReservationRepository
        extends JpaRepository<SeatReservation, UUID>, SeatReservationRepository {

    @Override
    boolean existsById(UUID bookingId);

    @Override
    SeatReservation save(SeatReservation reservation);

    /** Waits for any other transaction that is changing the reservation and returns its latest status. */
    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SeatReservation r where r.bookingId = :bookingId")
    Optional<SeatReservation> findForUpdate(UUID bookingId);

    /** Skips the reservations another transaction is changing: a payment event or another instance of this job. */
    @Override
    @Query(value = """
            select * from seat_reservation
            where status = 'LOCKED' and expires_at <= :now
            order by expires_at
            limit :batchSize
            for update skip locked
            """, nativeQuery = true)
    List<SeatReservation> findExpiredForUpdate(Instant now, int batchSize);
}
