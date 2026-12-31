package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.application.ServiceUnavailableException;
import com.bigfito.showcase.application.port.SeatInventory;
import com.bigfito.showcase.application.port.ShowRepository;
import com.bigfito.showcase.domain.SeatMap;
import com.bigfito.showcase.domain.SeatStatus;
import com.bigfito.showcase.domain.Show;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * Availability of every show, for the pages that also work without it.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class Availability {

    private final ShowRepository showRepository;
    private final SeatInventory seatInventory;

    /** @return free seats by show, or empty if the inventory does not answer */
    Map<String, Integer> freeSeats() {
        Map<String, Integer> free = new HashMap<>();
        seatMaps().forEach((showId, seats) -> free.put(showId, seats.with(SeatStatus.FREE).size()));
        return free;
    }

    /** Looks for a show where the ending is possible, starting with the one that the visitor has just seen. */
    NextEnding next(DemoEnding ending, Show current) {
        Map<String, SeatMap> seats = seatMaps();
        Show show = showRepository.findAll().stream()
                .filter(candidate -> seats.containsKey(candidate.id()) && ending.isPossible(seats.get(candidate.id())))
                .min(Comparator.comparing(candidate -> !candidate.equals(current)))
                .orElse(current);
        return new NextEnding(ending, show);
    }

    private Map<String, SeatMap> seatMaps() {
        Map<String, SeatMap> maps = new HashMap<>();
        try {
            for (Show show : showRepository.findAll()) {
                maps.put(show.id(), seatInventory.seatsOf(show.id()));
            }
            return maps;
        } catch (ServiceUnavailableException e) {
            log.warn("The page is shown without the free seats: {}", e.getMessage());
            return Map.of();
        }
    }
}
