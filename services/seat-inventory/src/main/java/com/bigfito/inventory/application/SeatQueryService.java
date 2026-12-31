package com.bigfito.inventory.application;

import com.bigfito.inventory.application.port.SeatRepository;
import com.bigfito.inventory.domain.Seat;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Tells how the seats are right now. It takes no locks, so a seat can change just after reading it: only the saga
 * decides who gets it.
 */
@Service
@RequiredArgsConstructor
public class SeatQueryService {

    private final SeatRepository seatRepository;

    /**
     * @throws ShowNotFoundException if the show has no seats
     */
    @Transactional(readOnly = true)
    public List<Seat> seatsOf(String showId) {
        List<Seat> seats = seatRepository.findByShowIdOrderById(showId);
        if (seats.isEmpty()) {
            throw new ShowNotFoundException(showId);
        }
        return seats;
    }
}
