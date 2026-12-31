package com.bigfito.showcase.adapter.out.booking;

import com.bigfito.showcase.application.BookingOutcome;
import com.bigfito.showcase.application.ServiceUnavailableException;
import com.bigfito.showcase.application.port.BookingGateway;
import com.bigfito.showcase.domain.Participant;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Calls the public API of booking-service, like any other client.
 */
@Component
@EnableConfigurationProperties(BookingApiProperties.class)
public class HttpBookingGateway implements BookingGateway {

    private static final String USER_ID = "showcase-visitor";

    private final RestClient restClient;

    public HttpBookingGateway(RestClient.Builder builder, BookingApiProperties properties) {
        this.restClient = builder.baseUrl(properties.url())
                .defaultHeaders(headers -> headers.setBasicAuth(properties.username(), properties.password()))
                .build();
    }

    @Override
    public String book(String showId, List<String> seatIds, long amount) {
        return call(() -> restClient.post().uri("/booking-service/bookSeat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new BookingRequest(showId, seatIds, USER_ID, amount))
                .retrieve().body(BookingResponse.class)).reservationId();
    }

    @Override
    public BookingOutcome outcomeOf(String bookingId) {
        return call(() -> restClient.get().uri("/booking-service/bookings/{id}", bookingId)
                .retrieve().body(BookingResponse.class)).status();
    }

    private static BookingResponse call(Supplier<BookingResponse> request) {
        try {
            return Optional.ofNullable(request.get())
                    .orElseThrow(() -> unavailable("it answered without a body", null));
        } catch (RestClientException e) {
            throw unavailable(e.getMessage(), e);
        }
    }

    private static ServiceUnavailableException unavailable(String reason, Exception cause) {
        return new ServiceUnavailableException(Participant.BOOKING, "booking-service failed: " + reason, cause);
    }

    private record BookingRequest(String showId, List<String> seatIds, String userId, long amount) {
    }

    private record BookingResponse(String reservationId, BookingOutcome status) {
    }
}
