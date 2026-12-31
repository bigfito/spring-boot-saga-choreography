package com.bigfito.inventory.application;

import com.bigfito.inventory.application.port.SeatRepository;
import com.bigfito.inventory.domain.Seat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

/**
 * Puts the seats of the demo shows on sale again, so the demo never runs out of them.
 */
@Service
@RequiredArgsConstructor
public class DemoSeatService {

    private final SeatRepository seatRepository;

    /**
     * Frees the seats sold before the given moment. Their sagas are over, so nothing is announced and the bookings
     * stay confirmed, as if the show had a new session.
     *
     * @return number of seats on sale again
     */
    @Transactional
    public int replenish(Collection<String> showIds, Instant soldBefore) {
        List<Seat> sold = seatRepository.findSoldSeatsForUpdate(showIds, soldBefore);
        sold.forEach(Seat::release);
        return sold.size();
    }
}
