package com.bigfito.showcase.adapter.out.inventory;

import com.bigfito.showcase.application.ServiceUnavailableException;
import com.bigfito.showcase.application.port.SeatInventory;
import com.bigfito.showcase.domain.Participant;
import com.bigfito.showcase.domain.SeatMap;
import com.bigfito.showcase.domain.SeatStatus;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the seats from the API of seat-inventory-service, never from its tables.
 */
@Component
@EnableConfigurationProperties(InventoryApiProperties.class)
public class HttpSeatInventory implements SeatInventory {

    private final RestClient restClient;

    public HttpSeatInventory(RestClient.Builder builder, InventoryApiProperties properties) {
        this.restClient = builder.baseUrl(properties.url()).build();
    }

    @Override
    public SeatMap seatsOf(String showId) {
        try {
            ShowSeatsResponse response = restClient.get().uri("/seat-inventory-service/shows/{showId}/seats", showId)
                    .retrieve().body(ShowSeatsResponse.class);
            if (response == null) {
                throw unavailable("it answered without a body", null);
            }
            return response.toSeatMap();
        } catch (RestClientException e) {
            throw unavailable(e.getMessage(), e);
        }
    }

    private static ServiceUnavailableException unavailable(String reason, Exception cause) {
        return new ServiceUnavailableException(Participant.INVENTORY, "seat-inventory-service failed: " + reason, cause);
    }

    /** Statuses with the names that the inventory uses. */
    private enum InventoryStatus {
        AVAILABLE(SeatStatus.FREE),
        LOCKED(SeatStatus.HELD),
        RESERVED(SeatStatus.SOLD);

        private final SeatStatus seatStatus;

        InventoryStatus(SeatStatus seatStatus) {
            this.seatStatus = seatStatus;
        }
    }

    private record SeatResponse(String seatNumber, InventoryStatus status) {
    }

    private record ShowSeatsResponse(List<SeatResponse> seats) {

        SeatMap toSeatMap() {
            Map<String, SeatStatus> map = new LinkedHashMap<>();
            seats.forEach(seat -> map.put(seat.seatNumber(), seat.status().seatStatus));
            return new SeatMap(map);
        }
    }
}
