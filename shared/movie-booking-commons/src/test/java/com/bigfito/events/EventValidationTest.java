package com.bigfito.events;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class EventValidationTest {

    private static final UUID BOOKING_ID = UUID.fromString("5fc00084-88dc-4a24-a92a-07beda207015");
    private static final Instant EXPIRES_AT = Instant.parse("2027-01-01T00:00:00Z");
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    @Test
    void acceptsValidEvents() {
        assertThat(invalidFields(booking(BOOKING_ID, "u1", "s1", List.of("A1"), 100, EXPIRES_AT))).isEmpty();
        assertThat(invalidFields(new BookingPaymentEvent(BOOKING_ID, false, 100))).isEmpty();
    }

    @ParameterizedTest
    @MethodSource
    void namesTheInvalidField(String field, Object event) {
        assertThat(invalidFields(event)).containsExactly(field);
    }

    static Stream<Arguments> namesTheInvalidField() {
        return Stream.of(
                arguments("bookingId", booking(null, "u1", "s1", List.of("A1"), 100, EXPIRES_AT)),
                arguments("userId", booking(BOOKING_ID, null, "s1", List.of("A1"), 100, EXPIRES_AT)),
                arguments("showId", booking(BOOKING_ID, "u1", "", List.of("A1"), 100, EXPIRES_AT)),
                arguments("seatIds", booking(BOOKING_ID, "u1", "s1", List.of(), 100, EXPIRES_AT)),
                arguments("seatIds[0].<list element>", booking(BOOKING_ID, "u1", "s1", List.of(" "), 100, EXPIRES_AT)),
                arguments("amount", booking(BOOKING_ID, "u1", "s1", List.of("A1"), 0, EXPIRES_AT)),
                arguments("expiresAt", booking(BOOKING_ID, "u1", "s1", List.of("A1"), 100, null)),
                arguments("bookingId", new BookingPaymentEvent(null, true, 100)),
                arguments("amount", new BookingPaymentEvent(BOOKING_ID, true, -1)),
                arguments("status", new SeatReservationEvent(BOOKING_ID, null, 100, null)));
    }

    @ParameterizedTest
    @CsvSource({
            "LOCKED,    ,                  true",
            "CONFIRMED, ,                  true",
            "REJECTED,  SEATS_UNAVAILABLE, true",
            "RELEASED,  PAYMENT_DECLINED,  true",
            "LOCKED,    PAYMENT_DECLINED,  false",
            "REJECTED,  ,                  false",
            "RELEASED,  ,                  false"
    })
    void requiresAReasonOnlyForFailures(SeatReservationStatus status, FailureReason reason, boolean valid) {
        assertThat(invalidFields(new SeatReservationEvent(BOOKING_ID, status, 100, reason)).isEmpty()).isEqualTo(valid);
    }

    @Test
    void theConsistencyCheckIsNotPartOfTheMessage() {
        String json = JsonMapper.shared().writeValueAsString(
                new SeatReservationEvent(BOOKING_ID, SeatReservationStatus.LOCKED, 100, null));

        assertThat(json).doesNotContainIgnoringCase("consistent");
    }

    @Test
    void theBookingIdTravelsAsText() {
        String json = JsonMapper.shared().writeValueAsString(new BookingPaymentEvent(BOOKING_ID, true, 100));

        assertThat(json).contains("\"bookingId\":\"5fc00084-88dc-4a24-a92a-07beda207015\"");
        assertThat(JsonMapper.shared().readValue(json, BookingPaymentEvent.class).bookingId()).isEqualTo(BOOKING_ID);
    }

    @Test
    void aBookingIdThatIsNotAUuidCannotBeRead() {
        assertThatThrownBy(() -> readPaymentOf("b1")).isInstanceOf(JacksonException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void aBlankBookingIdIsNotValid(String blank) {
        assertThat(invalidFields(readPaymentOf(blank))).containsExactly("bookingId");
    }

    private static BookingPaymentEvent readPaymentOf(String bookingId) {
        return JsonMapper.shared().readValue("""
                {"bookingId": "%s", "paymentCompleted": true, "amount": 100}""".formatted(bookingId),
                BookingPaymentEvent.class);
    }

    private static BookingCreatedEvent booking(UUID bookingId, String userId, String showId, List<String> seatIds,
                                               long amount, Instant expiresAt) {
        return new BookingCreatedEvent(bookingId, userId, showId, seatIds, amount, expiresAt);
    }

    private static List<String> invalidFields(Object event) {
        return VALIDATOR.validate(event).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString).toList();
    }
}
