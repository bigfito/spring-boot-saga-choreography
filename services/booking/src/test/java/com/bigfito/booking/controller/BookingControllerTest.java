package com.bigfito.booking.controller;

import com.bigfito.booking.dto.BookingResponse;
import com.bigfito.booking.exception.BookingNotFoundException;
import com.bigfito.booking.security.SecurityConfig;
import com.bigfito.booking.service.BookingService;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
    private static final String BOOKING_CODE = "0b7c0c3e-6d6a-4a0e-9a52-0d3f5f6f7a11";
    private static final String UNKNOWN_CODE = "5fc00084-88dc-4a24-a92a-07beda207015";
    private static final String VALID_BODY = """
            {"showId": "show-1", "seatIds": ["A1", "A2"], "userId": "user-1", "amount": 500}""";

    @Autowired
    private MockMvcTester mvc;
    @MockitoBean
    private BookingService bookingService;

    @Test
    void acceptsABookingAndTellsWhereToFollowIt() {
        when(bookingService.bookSeats(any())).thenReturn(new BookingResponse(BOOKING_CODE, "PENDING", null));

        MvcTestResult result = post(VALID_BODY);

        assertThat(result).hasStatus(HttpStatus.ACCEPTED)
                .hasHeader(HttpHeaders.LOCATION, "http://localhost/booking-service/bookings/" + BOOKING_CODE);
        assertThat(result).bodyJson().extractingPath("$.reservationId").isEqualTo(BOOKING_CODE);
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("PENDING");
    }

    @Test
    @DisplayName("Clients that still send the removed reservationId and timestamp fields are accepted")
    void ignoresFieldsThatAreNotPartOfTheRequest() {
        when(bookingService.bookSeats(any())).thenReturn(new BookingResponse(BOOKING_CODE, "PENDING", null));

        MvcTestResult result = post("""
                {"reservationId": "%s", "timestamp": "not-a-date",
                 "showId": "show-1", "seatIds": ["A1"], "userId": "user-1", "amount": 500}""".formatted("x".repeat(65)));

        assertThat(result).hasStatus(HttpStatus.ACCEPTED);
        assertThat(result).bodyJson().extractingPath("$.reservationId").isEqualTo(BOOKING_CODE);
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
        when(bookingService.findBooking(BOOKING_CODE))
                .thenReturn(new BookingResponse(BOOKING_CODE, "FAILED", "PAYMENT_DECLINED"));

        MvcTestResult result = mvc.get().uri(BOOKING, BOOKING_CODE).with(credentials()).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.status").isEqualTo("FAILED");
        assertThat(result).bodyJson().extractingPath("$.failureReason").isEqualTo("PAYMENT_DECLINED");
    }

    @Test
    void answers404ForAnUnknownBooking() {
        when(bookingService.findBooking(UNKNOWN_CODE)).thenThrow(new BookingNotFoundException(UNKNOWN_CODE));

        MvcTestResult result = mvc.get().uri(BOOKING, UNKNOWN_CODE).with(credentials()).exchange();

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
        when(bookingService.findBooking(BOOKING_CODE)).thenThrow(new IllegalStateException("secret detail"));

        MvcTestResult result = mvc.get().uri(BOOKING, BOOKING_CODE).with(credentials()).exchange();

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
        assertThat(mvc.get().uri(BOOKING, BOOKING_CODE)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(mvc.get().uri(BOOKING, BOOKING_CODE).with(httpBasic(USERNAME, "wrong")))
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
