package com.bigfito.inventory.adapter.in.web;

import com.bigfito.inventory.application.SeatQueryService;
import com.bigfito.inventory.application.ShowNotFoundException;
import com.bigfito.inventory.domain.Seat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@WebMvcTest(ShowController.class)
class ShowControllerTest {

    private static final String URL = "/seat-inventory-service/shows/{showId}/seats";

    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private SeatQueryService seatQueryService;

    @Test
    @DisplayName("Returns the status of each seat without the booking that holds it")
    void returnsTheSeats() {
        Seat held = new Seat("show", "A2");
        held.lockFor(UUID.randomUUID());
        when(seatQueryService.seatsOf("show")).thenReturn(List.of(new Seat("show", "A1"), held));

        assertThat(mvc.get().uri(URL, "show")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"showId": "show", "seats": [
                    {"seatNumber": "A1", "status": "AVAILABLE"},
                    {"seatNumber": "A2", "status": "LOCKED"}]}""");
    }

    @Test
    void unknownShowIsNotFound() {
        when(seatQueryService.seatsOf("nope")).thenThrow(new ShowNotFoundException("nope"));

        assertThat(mvc.get().uri(URL, "nope")).hasStatus(404).bodyJson()
                .extractingPath("$.errorCode").isEqualTo("SHOW_NOT_FOUND");
    }
}
