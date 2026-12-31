package com.javatechie.events;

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
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class EventValidationTest {

    private static final Instant EXPIRES_AT = Instant.parse("2027-01-01T00:00:00Z");
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    @Test
    void acceptsValidEvents() {
        assertThat(invalidFields(booking("b1", "u1", "s1", List.of("A1"), 100, EXPIRES_AT))).isEmpty();
        assertThat(invalidFields(new BookingPaymentEvent("b1", false, 100))).isEmpty();
    }

    @ParameterizedTest
    @MethodSource
    void namesTheInvalidField(String field, Object event) {
        assertThat(invalidFields(event)).containsExactly(field);
    }

    static Stream<Arguments> namesTheInvalidField() {
        return Stream.of(
                arguments("bookingId", booking(" ", "u1", "s1", List.of("A1"), 100, EXPIRES_AT)),
                arguments("userId", booking("b1", null, "s1", List.of("A1"), 100, EXPIRES_AT)),
                arguments("showId", booking("b1", "u1", "", List.of("A1"), 100, EXPIRES_AT)),
                arguments("seatIds", booking("b1", "u1", "s1", List.of(), 100, EXPIRES_AT)),
                arguments("seatIds[0].<list element>", booking("b1", "u1", "s1", List.of(" "), 100, EXPIRES_AT)),
                arguments("amount", booking("b1", "u1", "s1", List.of("A1"), 0, EXPIRES_AT)),
                arguments("expiresAt", booking("b1", "u1", "s1", List.of("A1"), 100, null)),
                arguments("bookingId", new BookingPaymentEvent(null, true, 100)),
                arguments("amount", new BookingPaymentEvent("b1", true, -1)),
                arguments("status", new SeatReservationEvent("b1", null, 100, null)));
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
        assertThat(invalidFields(new SeatReservationEvent("b1", status, 100, reason)).isEmpty()).isEqualTo(valid);
    }

    @Test
    void theConsistencyCheckIsNotPartOfTheMessage() {
        String json = JsonMapper.shared().writeValueAsString(
                new SeatReservationEvent("b1", SeatReservationStatus.LOCKED, 100, null));

        assertThat(json).doesNotContainIgnoringCase("consistent");
    }

    private static BookingCreatedEvent booking(String bookingId, String userId, String showId, List<String> seatIds,
                                               long amount, Instant expiresAt) {
        return new BookingCreatedEvent(bookingId, userId, showId, seatIds, amount, expiresAt);
    }

    private static List<String> invalidFields(Object event) {
        return VALIDATOR.validate(event).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString).toList();
    }
}
