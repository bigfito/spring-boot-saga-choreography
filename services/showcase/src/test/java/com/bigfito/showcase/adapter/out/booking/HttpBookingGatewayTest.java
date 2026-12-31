package com.bigfito.showcase.adapter.out.booking;

import com.bigfito.showcase.application.BookingOutcome;
import com.bigfito.showcase.application.ServiceUnavailableException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@RestClientTest(HttpBookingGateway.class)
@TestPropertySource(properties = {"app.booking-api.url=http://booking", "app.booking-api.username=client",
        "app.booking-api.password=test-only"})
class HttpBookingGatewayTest {

    @Autowired
    private HttpBookingGateway gateway;
    @Autowired
    private MockRestServiceServer server;

    @Test
    void booksWithCredentials() {
        server.expect(requestTo("http://booking/booking-service/bookSeat"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION,
                        "Basic " + HttpHeaders.encodeBasicAuth("client", "test-only", null)))
                .andExpect(content().json("""
                        {"showId":"SHOW_101","seatIds":["A1"],"userId":"showcase-visitor","amount":1000}"""))
                .andRespond(withStatus(HttpStatus.ACCEPTED).contentType(MediaType.APPLICATION_JSON)
                        .body("""
                                {"reservationId":"b-1","status":"PENDING","failureReason":null}"""));

        assertThat(gateway.book("SHOW_101", List.of("A1"), 1000)).isEqualTo("b-1");
    }

    @Test
    void readsTheOutcome() {
        server.expect(requestTo("http://booking/booking-service/bookings/b-1"))
                .andRespond(withSuccess("""
                        {"reservationId":"b-1","status":"FAILED","failureReason":"PAYMENT_DECLINED"}""",
                        MediaType.APPLICATION_JSON));

        assertThat(gateway.outcomeOf("b-1")).isEqualTo(BookingOutcome.FAILED);
    }

    @Test
    @DisplayName("Any HTTP error means that the booking is not available")
    void translatesErrors() {
        server.expect(requestTo("http://booking/booking-service/bookings/b-1"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> gateway.outcomeOf("b-1")).isInstanceOf(ServiceUnavailableException.class);
    }

    @Test
    void keepsThePasswordOutOfTheLogs() {
        var properties = new BookingApiProperties(URI.create("http://booking"), "client", "test-only");

        assertThat(properties.toString()).doesNotContain("test-only");
    }
}
