package com.bigfito.showcase.adapter.in.web;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.showcase.adapter.out.catalog.DemoShowRepository;
import com.bigfito.showcase.adapter.out.memory.InMemorySagaRepository;
import com.bigfito.showcase.adapter.out.simulation.PaymentOutageSimulator;
import com.bigfito.showcase.application.SagaService;
import com.bigfito.showcase.application.ServiceUnavailableException;
import com.bigfito.showcase.application.port.BookingGateway;
import com.bigfito.showcase.application.port.SeatInventory;
import com.bigfito.showcase.config.ShowcaseConfig;
import com.bigfito.showcase.domain.Participant;
import com.bigfito.showcase.domain.SagaMessage;
import com.bigfito.showcase.domain.SagaStep;
import com.bigfito.showcase.domain.SeatMap;
import com.bigfito.showcase.domain.SeatStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static com.bigfito.showcase.domain.SagaStep.BOOKING_CONFIRMED;
import static com.bigfito.showcase.domain.SagaStep.BOOKING_FAILED;
import static com.bigfito.showcase.domain.SagaStep.PAYMENT_COMPLETED;
import static com.bigfito.showcase.domain.SagaStep.PAYMENT_DECLINED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_EXPIRED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_LOCKED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_REJECTED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_RELEASED;
import static com.bigfito.showcase.domain.SagaStep.SEATS_SOLD;
import static com.bigfito.showcase.domain.SagaStep.SEATS_TOO_LATE;
import static com.bigfito.showcase.domain.SeatStatus.FREE;
import static com.bigfito.showcase.domain.SeatStatus.HELD;
import static com.bigfito.showcase.domain.SeatStatus.SOLD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Renders the real templates and texts. Only the other services are mocks.
 */
@WebMvcTest({ShowController.class, BookingController.class})
@Import({ShowcaseConfig.class, SagaService.class, Availability.class, SagaStream.class, InMemorySagaRepository.class,
        DemoShowRepository.class, PaymentOutageSimulator.class})
class PagesTest {

    /** How Thymeleaf shows a text that is not in messages.properties. */
    private static final String MISSING_TEXT = "??";

    @Autowired
    private MockMvcTester mvc;
    @Autowired
    private SagaService sagaService;
    @MockitoBean
    private BookingGateway bookingGateway;
    @MockitoBean
    private SeatInventory seatInventory;

    private final String bookingId = UUID.randomUUID().toString();

    @BeforeEach
    void loadSeats() {
        seatsAre("SHOW_101", FREE, FREE, HELD, SOLD, FREE);
        seatsAre("SHOW_202", FREE, SOLD, HELD, SOLD, SOLD);
        seatsAre("SHOW_303", SOLD, SOLD, SOLD, SOLD, SOLD);
    }

    @Test
    void homeShowsTheThreeFilms() {
        assertThat(page("/")).contains("Último tren a Marte", "Marea alta", "La relojera de Lisboa",
                "href=\"/shows/SHOW_202\"", "seat-inventory-service",
                "Sala 1, 3 butacas libres", "Sala 2, 1 butaca libre", "Sala 3, sin butacas libres").doesNotContain(MISSING_TEXT);
    }

    @ParameterizedTest
    @EnumSource(DemoEnding.class)
    @DisplayName("Each ending selects the seats that cause it")
    void seatsForEachEnding(DemoEnding ending) {
        String html = page("/shows/SHOW_101?ending=" + ending);

        String amount = switch (ending) {
            case SUCCESS -> "2000";
            case DECLINED -> "3000";
            case TAKEN, OUTAGE -> "1000";
        };
        assertThat(html).contains("Reservar por %s créditos".formatted(amount)).doesNotContain(MISSING_TEXT);
        assertThat(html.split("checked=\"checked\"")).hasSize(Integer.parseInt(amount) / 1000 + 1);
    }

    @Test
    @DisplayName("Without inventory the films are still shown, but the seats are not")
    void worksWithoutInventoryWhereItCan() {
        when(seatInventory.seatsOf(any()))
                .thenThrow(new ServiceUnavailableException(Participant.INVENTORY, "down", null));

        assertThat(page("/")).contains("Marea alta", "Sala 2<").doesNotContain("libre<", "libres<", MISSING_TEXT);
        assertThat(mvc.get().uri("/shows/SHOW_101")).hasStatus(503)
                .bodyText().contains("Inventario no contesta").doesNotContain(MISSING_TEXT);
    }

    @Test
    @DisplayName("An ending without enough seats cannot be chosen, and the page says why")
    void impossibleEndingIsDisabled() {
        String html = page("/shows/SHOW_202?ending=DECLINED");

        assertThat(html).contains("no quedan butacas suficientes", "Elige una butaca", "data-ending=\"SUCCESS\"")
                .doesNotContain("data-ending=\"DECLINED\"", "checked=\"checked\"", MISSING_TEXT);
    }

    @Test
    void showWithoutFreeSeatsOnlyOffersTheTakenSeat() {
        assertThat(page("/shows/SHOW_303")).contains("no quedan butacas suficientes", "data-ending=\"TAKEN\"")
                .doesNotContain("data-ending=\"SUCCESS\"", "data-ending=\"OUTAGE\"", MISSING_TEXT);
    }

    @Test
    @DisplayName("The result suggests the next ending in a show that has seats for it")
    void suggestsAPossibleEnding() {
        book();
        List.of(SEATS_LOCKED, PAYMENT_COMPLETED, SEATS_SOLD, BOOKING_CONFIRMED)
                .forEach(step -> sagaService.stepTaken(bookingId, step, null));
        String result = "/bookings/" + bookingId + "/result";

        assertThat(page(result)).contains("/shows/SHOW_101?ending=DECLINED", "Probar otro final: El pago se rechaza<");

        seatsAre("SHOW_101", SOLD, SOLD, HELD, SOLD, FREE);
        seatsAre("SHOW_303", FREE, FREE, FREE, SOLD, FREE);
        assertThat(page(result)).contains("/shows/SHOW_303?ending=DECLINED",
                "Probar otro final: El pago se rechaza, en La relojera de Lisboa").doesNotContain(MISSING_TEXT);
    }

    static Stream<Arguments> endings() {
        return Stream.of(
                Arguments.of("Tu entrada está confirmada",
                        List.of(SEATS_LOCKED, PAYMENT_COMPLETED, SEATS_SOLD, BOOKING_CONFIRMED)),
                Arguments.of("el pago se rechazó",
                        List.of(SEATS_LOCKED, PAYMENT_DECLINED, SEATS_RELEASED, BOOKING_FAILED)),
                Arguments.of("A1 y A2 no están libres", List.of(SEATS_REJECTED, BOOKING_FAILED)),
                Arguments.of("se acabó el tiempo", List.of(SEATS_TOO_LATE, BOOKING_FAILED)),
                Arguments.of("2000 créditos devueltos",
                        List.of(SEATS_LOCKED, PAYMENT_COMPLETED, SEATS_EXPIRED, BOOKING_FAILED)));
    }

    @ParameterizedTest
    @MethodSource("endings")
    @DisplayName("Every step and the result of every ending have all their texts")
    void rendersEveryEnding(String expectedResult, List<SagaStep> steps) {
        book();
        steps.forEach(step -> sagaService.stepTaken(bookingId, step, null));

        for (int step = 1; step <= steps.size() + 1; step++) {
            assertThat(page("/bookings/" + bookingId + "/steps/" + step))
                    .contains("data-step=\"" + step + "\"").doesNotContain(MISSING_TEXT, "<html");
        }
        assertThat(page("/bookings/" + bookingId + "/result")).contains(expectedResult).doesNotContain(MISSING_TEXT);
    }

    @Test
    @DisplayName("The event of a step is shown with its fields, without the empty ones")
    void showsTheEvent() {
        book();
        var event = new BookingCreatedEvent(UUID.fromString(bookingId), "showcase-visitor", "SHOW_101", List.of("A1", "A2"), 2000,
                Instant.parse("2027-01-01T10:00:00Z"));
        sagaService.bookingCreated(bookingId, "SHOW_101", List.of("A1", "A2"), 2000,
                new SagaMessage("movie-booking-events", event));

        assertThat(page("/bookings/" + bookingId))
                .contains("BookingCreatedEvent en movie-booking-events", "2027-01-01T10:00:00Z", bookingId);
    }

    @Test
    void bookingRedirectsToItsSaga() {
        when(bookingGateway.book("SHOW_101", List.of("A1", "A2"), 2000)).thenReturn(bookingId);

        MvcTestResult result = mvc.post().uri("/bookings").param("showId", "SHOW_101").param("seatIds", "A1", "A2")
                .exchange();

        assertThat(result).hasStatus3xxRedirection().hasRedirectedUrl("/bookings/" + bookingId);
    }

    @Test
    @DisplayName("The simulated outage is labelled as such in all its pages")
    void labelsTheSimulation() {
        MvcTestResult result = mvc.post().uri("/bookings").param("showId", "SHOW_101").param("seatIds", "A1")
                .param("outage", "true").exchange();
        String url = result.getResponse().getRedirectedUrl();

        for (int step = 1; step <= 5; step++) {
            assertThat(page(url + "/steps/" + step)).contains("Final simulado").doesNotContain(MISSING_TEXT);
        }
        assertThat(page(url + "/result")).contains("Final simulado", "se acabó el tiempo")
                .doesNotContain(MISSING_TEXT);
    }

    @Test
    void resultOfARunningSagaGoesBackToIt() {
        book();

        assertThat(mvc.get().uri("/bookings/{id}/result", bookingId)).hasRedirectedUrl("/bookings/" + bookingId);
    }

    @ParameterizedTest
    @CsvSource({"/shows/SHOW_999", "/bookings/unknown", "/bookings/unknown/events", "/bookings/unknown/result"})
    void unknownPagesAreNotFound(String url) {
        MvcTestResult result = mvc.get().uri(url).exchange();

        assertThat(result).hasStatus(404).bodyText().contains("No encontramos esa página")
                .doesNotContain(MISSING_TEXT);
    }

    @Test
    void invalidSeatsAreABadRequest() {
        assertThat(mvc.post().uri("/bookings").param("showId", "SHOW_101").param("seatIds", "Z9")).hasStatus(400)
                .bodyText().contains("Esa reserva no se puede pedir");
    }

    @Test
    void tellsThatBookingIsDown() {
        when(bookingGateway.book(any(), any(), anyLong())).thenThrow(new ServiceUnavailableException(Participant.BOOKING, "down", null));

        assertThat(mvc.post().uri("/bookings").param("showId", "SHOW_101").param("seatIds", "A1")).hasStatus(503)
                .bodyText().contains("Reservas no contesta");
    }

    private void seatsAre(String showId, SeatStatus... statuses) {
        Map<String, SeatStatus> seats = new LinkedHashMap<>();
        for (SeatStatus status : statuses) {
            seats.put("A" + (seats.size() + 1), status);
        }
        when(seatInventory.seatsOf(showId)).thenReturn(new SeatMap(seats));
    }

    private void book() {
        when(bookingGateway.book(eq("SHOW_101"), any(), eq(2000L))).thenReturn(bookingId);
        assertThat(mvc.post().uri("/bookings").param("showId", "SHOW_101").param("seatIds", "A1", "A2"))
                .hasStatus3xxRedirection();
    }

    private String page(String url) {
        MvcTestResult result = mvc.get().uri(url).exchange();
        assertThat(result).hasStatusOk();
        return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }
}
