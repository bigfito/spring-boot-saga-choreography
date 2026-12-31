package com.bigfito.inventory.adapter.out.persistence;

import com.bigfito.inventory.application.port.SeatRepository;
import com.bigfito.inventory.domain.Seat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * The queries for update lock the seats ordered by id. As every transaction locks them in the same order,
 * two of them can wait for each other but never deadlock.
 */
public interface SpringDataSeatRepository
        extends JpaRepository<Seat, Long>, SeatRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.showId = :showId and s.seatNumber in :seatNumbers order by s.id")
    List<Seat> findSeatsForUpdate(String showId, Collection<String> seatNumbers);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.currentBookingId in :bookingIds order by s.id")
    List<Seat> findSeatsOfBookingsForUpdate(Collection<UUID> bookingIds);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s from Seat s
            where s.showId in :showIds and s.status = RESERVED and s.updatedAt <= :soldBefore
              and exists (select 1 from SeatReservation r
                          where r.bookingId = s.currentBookingId and r.expiresAt <= instant)
            order by s.id
            """)
    List<Seat> findSoldSeatsForUpdate(Collection<String> showIds, Instant soldBefore);
}
