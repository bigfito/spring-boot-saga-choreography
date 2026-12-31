package com.bigfito.inventory.adapter.out.persistence;

import com.bigfito.inventory.application.port.SeatInventoryRepository;
import com.bigfito.inventory.domain.SeatInventory;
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
public interface SpringDataSeatInventoryRepository
        extends JpaRepository<SeatInventory, Long>, SeatInventoryRepository {

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SeatInventory s where s.showId = :showId and s.seatNumber in :seatNumbers order by s.id")
    List<SeatInventory> findSeatsForUpdate(String showId, Collection<String> seatNumbers);

    @Override
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SeatInventory s where s.currentBookingId in :bookingIds order by s.id")
    List<SeatInventory> findSeatsOfBookingsForUpdate(Collection<String> bookingIds);
}
