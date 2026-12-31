package com.bigfito.inventory.repository;

import com.bigfito.inventory.entity.SeatInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

/**
 * Both queries lock the seats ordered by id. As every transaction locks them in the same order,
 * two of them can wait for each other but never deadlock.
 */
public interface SeatInventoryRepository extends JpaRepository<SeatInventory, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SeatInventory s where s.showId = :showId and s.seatNumber in :seatNumbers order by s.id")
    List<SeatInventory> findSeatsForUpdate(String showId, Collection<String> seatNumbers);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SeatInventory s where s.currentBookingId in :bookingIds order by s.id")
    List<SeatInventory> findSeatsOfBookingsForUpdate(Collection<String> bookingIds);
}
