package com.bigfito.booking.adapter.in.web;

import com.bigfito.booking.application.BookSeatsCommand;
import com.bigfito.booking.application.BookingNotFoundException;
import com.bigfito.booking.application.BookingService;
import com.bigfito.booking.domain.Booking;
import com.bigfito.booking.domain.BookingFailureReason;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;

@WebMvcTest(controllers = BookingController.class,
        properties = {"app.security.username=" + BookingControllerTest.USERNAME,
                "app.security.password=" + BookingControllerTest.PASSWORD})
@Import(SecurityConfig.class)
class BookingControllerTest {

    static final String USERNAME = "test-client";
    static final String PASSWORD = "test-password";

    private static final String BOOK_SEAT = "/booking-service/bookSeat";
    private static final String BOOKING = "/booking-service/bookings/{reservationId}";
    private static final UUID UNKNOWN_ID = UUID.fromString("5fc00084-88dc-4a24-a92a-07beda207015");
    private static final String VALID_BODY = """
            {"showId": "show-1", "seatIds": ["A1", "A2"], "userId": "user-1", "amount": 500}""";

    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private BookingService bookingService;

    private final Booking booking = new Booking("show-1", "user-1", List.of("A1", "A2"), 500, Duration.ofMinutes(2));
    private final String reservationId = booking.getBookingId().toString();

    @Test
    void acceptsABookingAndTellsWhereToFollowIt() {
        when(bookingService.bookSeats(any())).thenReturn(booking);

        MvcTestResult result = post(VALID_BODY);

        assertThat(result).hasStatus(HttpStatus.ACCEPTED)
                .hasHeader(HttpHeaders.LOCATION, "http://localhost/booking-service/bookings/" + reservationId);
        assertThat(result).bodyJson().extractingPath("$.reservationId").isEqualTo(reservationId);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("PENDING");
        verify(bookingService).bookSeats(new BookSeatsCommand("show-1", List.of("A1", "A2"), "user-1", 500));
    }

    @Test
    @DisplayName("Clients that still send the removed reservationId and timestamp fields are accepted")
    void ignoresFieldsThatAreNotPartOfTheRequest() {
        when(bookingService.bookSeats(any())).thenReturn(booking);

        MvcTestResult result = post("""
                {"reservationId": "%s", "timestamp": "not-a-date",
                 "showId": "show-1", "seatIds": ["A1"], "userId": "user-1", "amount": 500}""".formatted("x".repeat(65)));

        assertThat(result).hasStatus(HttpStatus.ACCEPTED);
        assertThat(result).bodyJson().extractingPath("$.reservationId").isEqualTo(reservationId);
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', textBlock = """
            amount     | {"showId": "s1", "seatIds": ["A1"], "userId": "u1", "amount": -5}
            amount     | {"showId": "s1", "seatIds": ["A1"], "userId": "u1", "amount": 0}
            seatIds    | {"showId": "s1", "seatIds": [],     "userId": "u1", "amount": 5}
            seatIds[0] | {"showId": "s1", "seatIds": [" "],  "userId": "u1", "amount": 5}
            seatIds    | {"showId": "s1", "seatIds": ["1","2","3","4","5","6","7","8","9","10","11"], "userId": "u1", "amount": 5}
            showId     | {"showId": " ",  "seatIds": ["A1"], "userId": "u1", "amount": 5}
            userId     | {"showId": "s1", "seatIds": ["A1"], "userId": "",   "amount": 5}
            """)
    void rejectsInvalidFieldsNamingThem(String invalidField, String body) {
        MvcTestResult result = post(body);

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactly(invalidField);
        verifyNoInteractions(bookingService);
    }

    @Test
    void rejectsABodyThatIsNotJson() {
        MvcTestResult result = post("not json");

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("MALFORMED_REQUEST");
    }

    @Test
    void returnsTheStatusAndFailureReasonOfABooking() {
        booking.fail(BookingFailureReason.PAYMENT_DECLINED);
        when(bookingService.findBooking(booking.getBookingId())).thenReturn(booking);

        MvcTestResult result = mvc.get().uri(BOOKING, reservationId).with(credentials()).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("FAILED");
        assertThat(result).bodyJson().extractingPath("$.failureReason").isEqualTo("PAYMENT_DECLINED");
    }

    @Test
    void answers404ForAnUnknownBooking() {
        when(bookingService.findBooking(UNKNOWN_ID)).thenThrow(new BookingNotFoundException(UNKNOWN_ID));

        MvcTestResult result = mvc.get().uri(BOOKING, UNKNOWN_ID).with(credentials()).exchange();

        assertThat(result).hasStatus(HttpStatus.NOT_FOUND).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("BOOKING_NOT_FOUND");
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-a-uuid", "0B7C0C3E-6D6A-4A0E-9A52-0D3F5F6F7A11"})
    void rejectsAReservationIdThatIsNotALowercaseUuid(String invalidId) {
        MvcTestResult result = mvc.get().uri(BOOKING, invalidId).with(credentials()).exchange();

        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("VALIDATION_FAILED");
        assertThat(result).bodyJson().extractingPath("$.errors[*].field").asArray().containsExactly("reservationId");
        verifyNoInteractions(bookingService);
    }

    @Test
    void hidesTheDetailsOfAnUnexpectedError() {
        when(bookingService.findBooking(booking.getBookingId())).thenThrow(new IllegalStateException("secret detail"));

        MvcTestResult result = mvc.get().uri(BOOKING, reservationId).with(credentials()).exchange();

        assertThat(result).hasStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("INTERNAL_ERROR");
        assertThat(result).bodyText().doesNotContain("secret detail");
    }

    @Test
    void addsAnErrorCodeToTheErrorsDetectedBySpring() {
        MvcTestResult result = mvc.get().uri(BOOK_SEAT).with(credentials()).exchange();

        assertThat(result).hasStatus(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(result).bodyJson().extractingPath("$.errorCode").isEqualTo("METHOD_NOT_ALLOWED");
    }

    @Test
    void requiresCredentials() {
        assertThat(mvc.post().uri(BOOK_SEAT).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.get().uri(BOOKING, reservationId)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.get().uri(BOOKING, reservationId).with(httpBasic(USERNAME, "wrong")))
                .hasStatus(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(bookingService);
    }

    private MvcTestResult post(String body) {
        return mvc.post().uri(BOOK_SEAT).with(credentials())
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static RequestPostProcessor credentials() {
        return httpBasic(USERNAME, PASSWORD);
    }
}
