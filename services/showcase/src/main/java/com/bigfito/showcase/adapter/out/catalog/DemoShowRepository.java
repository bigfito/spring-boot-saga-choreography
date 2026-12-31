package com.bigfito.showcase.adapter.out.catalog;

import com.bigfito.showcase.application.port.ShowRepository;
import com.bigfito.showcase.domain.Show;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Films of the demo shows that seat-inventory-service loads. The inventory only knows their seats.
 */
@Repository
public class DemoShowRepository implements ShowRepository {

    private static final List<Show> SHOWS = List.of(
            new Show("SHOW_101", "Último tren a Marte", 1),
            new Show("SHOW_202", "Marea alta", 2),
            new Show("SHOW_303", "La relojera de Lisboa", 3));

    @Override
    public List<Show> findAll() {
        return SHOWS;
    }

    @Override
    public Optional<Show> findById(String showId) {
        return SHOWS.stream().filter(show -> show.id().equals(showId)).findFirst();
    }
}
