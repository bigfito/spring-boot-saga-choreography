package com.bigfito.showcase.adapter.out.inventory;

import com.bigfito.showcase.application.ServiceUnavailableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

import static com.bigfito.showcase.domain.SeatStatus.FREE;
import static com.bigfito.showcase.domain.SeatStatus.HELD;
import static com.bigfito.showcase.domain.SeatStatus.SOLD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(HttpSeatInventory.class)
@TestPropertySource(properties = "app.inventory-api.url=http://inventory")
class HttpSeatInventoryTest {

    private static final String URL = "http://inventory/seat-inventory-service/shows/SHOW_101/seats";

    @Autowired
    private HttpSeatInventory inventory;
    @Autowired
    private MockRestServiceServer server;

    @Test
    @DisplayName("Translates the statuses of the inventory and keeps the order of the seats")
    void readsTheSeats() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""
                {"showId":"SHOW_101","seats":[{"seatNumber":"A2","status":"RESERVED"},
                {"seatNumber":"A1","status":"AVAILABLE"},{"seatNumber":"A3","status":"LOCKED"}]}""",
                MediaType.APPLICATION_JSON));

        assertThat(inventory.seatsOf("SHOW_101").seats())
                .containsExactly(entry("A2", SOLD), entry("A1", FREE), entry("A3", HELD));
    }

    @Test
    void translatesErrors() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> inventory.seatsOf("SHOW_101")).isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    @DisplayName("A status that this service does not know is an error, not a free seat")
    void rejectsUnknownStatus() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""
                {"seats":[{"seatNumber":"A1","status":"BROKEN"}]}""", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> inventory.seatsOf("SHOW_101")).isInstanceOf(ServiceUnavailableException.class);
    }
}
