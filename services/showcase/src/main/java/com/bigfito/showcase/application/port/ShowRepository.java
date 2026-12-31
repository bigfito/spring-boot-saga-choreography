package com.bigfito.showcase.application.port;

import com.bigfito.showcase.domain.Show;

import java.util.List;
import java.util.Optional;

public interface ShowRepository {

    List<Show> findAll();

    Optional<Show> findById(String showId);
}
