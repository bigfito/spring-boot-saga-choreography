package com.bigfito.showcase.application;

import java.util.List;

public record BookSeatsCommand(String showId, List<String> seatIds) {

    public BookSeatsCommand {
        seatIds = seatIds == null ? List.of() : seatIds.stream().distinct().sorted().toList();
    }
}
