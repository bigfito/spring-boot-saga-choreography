package com.bigfito.showcase.adapter.out.catalog;

import com.bigfito.showcase.application.port.ShowRepository;
import com.bigfito.showcase.domain.SeatStatus;
import com.bigfito.showcase.domain.Show;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.bigfito.showcase.domain.SeatStatus.FREE;
import static com.bigfito.showcase.domain.SeatStatus.HELD;
import static com.bigfito.showcase.domain.SeatStatus.SOLD;

/**
 * The demo shows, with the seats as seat-inventory-service loads them. The map does not know which ones were sold
 * later, because the inventory has no API to ask for them.
 */
@Repository
public class DemoShowRepository implements ShowRepository {

    private static final List<Show> SHOWS = List.of(
            new Show("SHOW_101", "Último tren a Marte", 1, seats("A", FREE, FREE, HELD, SOLD, FREE)),
            new Show("SHOW_202", "Marea alta", 2, seats("B", FREE, FREE, HELD, FREE, SOLD)),
            new Show("SHOW_303", "La relojera de Lisboa", 3, seats("C", FREE, HELD, FREE, SOLD, FREE)));

    @Override
    public List<Show> findAll() {
        return SHOWS;
    }

    @Override
    public Optional<Show> findById(String showId) {
        return SHOWS.stream().filter(show -> show.id().equals(showId)).findFirst();
    }

    private static Map<String, SeatStatus> seats(String row, SeatStatus... statuses) {
        Map<String, SeatStatus> seats = new LinkedHashMap<>();
        for (SeatStatus status : statuses) {
            seats.put(row + (seats.size() + 1), status);
        }
        return seats;
    }
}
