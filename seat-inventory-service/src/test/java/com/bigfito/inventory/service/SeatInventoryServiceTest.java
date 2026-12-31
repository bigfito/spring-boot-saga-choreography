package com.bigfito.inventory.service;

import com.bigfito.events.BookingCreatedEvent;
import com.bigfito.events.BookingPaymentEvent;
import com.bigfito.events.FailureReason;
import com.bigfito.events.SeatReservationEvent;
import com.bigfito.events.SeatReservationStatus;
import com.bigfito.inventory.entity.SeatInventory;
import com.bigfito.inventory.entity.SeatReservation;
import com.bigfito.inventory.entity.SeatStatus;
import com.bigfito.inventory.repository.SeatInventoryRepository;
import com.bigfito.inventory.repository.SeatReservationRepository;
import com.bigfito.messaging.outbox.OutboxPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.bigfito.events.FailureReason.BOOKING_EXPIRED;
import static com.bigfito.events.FailureReason.PAYMENT_DECLINED;
import static com.bigfito.events.FailureReason.SEATS_UNAVAILABLE;
import static com.bigfito.events.SeatReservationStatus.CONFIRMED;
import static com.bigfito.events.SeatReservationStatus.LOCKED;
import static com.bigfito.events.SeatReservationStatus.REJECTED;
import static com.bigfito.events.SeatReservationStatus.RELEASED;
import static com.bigfito.messaging.kafka.KafkaConstants.SEAT_RESERVED_TOPIC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SeatInventoryServiceTest {

    private static final String BOOKING_ID = "b1";
    private static final String SHOW_ID = "show";
    private static final long AMOUNT = 500;

    @Mock
    private SeatInventoryRepository seatRepository;
    @Mock
    private SeatReservationRepository reservationRepository;
    @Mock
    private OutboxPublisher outboxPublisher;
    @InjectMocks
    private SeatInventoryService service;

    @Test
    @DisplayName("Locks the seats when all of them are available, counting a repeated seat once")
    void locksAvailableSeats() {
        SeatInventory first = seat("A1", SeatStatus.AVAILABLE);
        SeatInventory second = seat("A2", SeatStatus.AVAILABLE);
        when(seatRepository.findSeatsForUpdate(SHOW_ID, Set.of("A1", "A2"))).thenReturn(List.of(first, second));

        service.handleBooking(booking("A1", "A2", "A1"));

        assertThat(List.of(first, second)).allSatisfy(seat -> {
            assertThat(seat.getStatus()).isEqualTo(SeatStatus.LOCKED);
            assertThat(seat.getCurrentBookingId()).isEqualTo(BOOKING_ID);
        });
        verifySavedAndPublished(LOCKED, null);
    }

    @Test
    @DisplayName("Rejects the booking and locks nothing when a seat does not exist")
    void rejectsMissingSeat() {
        SeatInventory existing = seat("A1", SeatStatus.AVAILABLE);
        when(seatRepository.findSeatsForUpdate(SHOW_ID, Set.of("A1", "Z9"))).thenReturn(List.of(existing));

        service.handleBooking(booking("A1", "Z9"));

        assertThat(existing.isAvailable()).isTrue();
        verifySavedAndPublished(REJECTED, SEATS_UNAVAILABLE);
    }

    @ParameterizedTest
    @EnumSource(value = SeatStatus.class, names = {"LOCKED", "RESERVED"})
    @DisplayName("Rejects the booking and locks nothing when a seat is taken")
    void rejectsTakenSeat(SeatStatus taken) {
        SeatInventory free = seat("A1", SeatStatus.AVAILABLE);
        when(seatRepository.findSeatsForUpdate(SHOW_ID, Set.of("A1", "A2")))
                .thenReturn(List.of(free, seat("A2", taken)));

        service.handleBooking(booking("A1", "A2"));

        assertThat(free.isAvailable()).isTrue();
        verifySavedAndPublished(REJECTED, SEATS_UNAVAILABLE);
    }

    @Test
    @DisplayName("Rejects a booking without seats")
    void rejectsBookingWithoutSeats() {
        service.handleBooking(booking());

        verifySavedAndPublished(REJECTED, SEATS_UNAVAILABLE);
    }

    @Test
    @DisplayName("Rejects an expired booking without looking at the seats")
    void rejectsExpiredBooking() {
        service.handleBooking(new BookingCreatedEvent(BOOKING_ID, "user", SHOW_ID, List.of("A1"), AMOUNT,
                Instant.now().minusSeconds(1)));

        verifyNoInteractions(seatRepository);
        verifySavedAndPublished(REJECTED, BOOKING_EXPIRED);
    }

    @Test
    @DisplayName("Ignores a booking that already has a reservation")
    void ignoresDuplicatedBooking() {
        when(reservationRepository.existsById(BOOKING_ID)).thenReturn(true);

        service.handleBooking(booking("A1"));

        verify(reservationRepository, never()).save(any());
        verifyNoInteractions(seatRepository, outboxPublisher);
    }

    @Test
    @DisplayName("Sells the seats when the booking is paid")
    void confirmsPaidBooking() {
        SeatReservation reservation = SeatReservation.locked(booking("A1"));
        SeatInventory seat = seat("A1", SeatStatus.LOCKED);
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.of(reservation));
        when(seatRepository.findSeatsOfBookingsForUpdate(List.of(BOOKING_ID))).thenReturn(List.of(seat));

        service.handlePayment(new BookingPaymentEvent(BOOKING_ID, true, AMOUNT));

        assertThat(seat.getStatus()).isEqualTo(SeatStatus.RESERVED);
        assertThat(seat.getCurrentBookingId()).isEqualTo(BOOKING_ID);
        verifyPublished(CONFIRMED, null);
    }

    @Test
    @DisplayName("Gives the seats back when the payment is declined")
    void releasesDeclinedBooking() {
        SeatReservation reservation = SeatReservation.locked(booking("A1"));
        SeatInventory seat = seat("A1", SeatStatus.LOCKED);
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.of(reservation));
        when(seatRepository.findSeatsOfBookingsForUpdate(List.of(BOOKING_ID))).thenReturn(List.of(seat));

        // The outgoing event carries the amount stored in the reservation, not the one in the payment event.
        service.handlePayment(new BookingPaymentEvent(BOOKING_ID, false, AMOUNT + 100));

        assertThat(seat.isAvailable()).isTrue();
        assertThat(seat.getCurrentBookingId()).isNull();
        verifyPublished(RELEASED, PAYMENT_DECLINED);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Ignores a payment event when the reservation is no longer locked")
    void ignoresPaymentOfFinishedReservation(boolean paid) {
        SeatReservation reservation = SeatReservation.locked(booking("A1"));
        reservation.release(BOOKING_EXPIRED);
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.of(reservation));

        service.handlePayment(new BookingPaymentEvent(BOOKING_ID, paid, AMOUNT));

        assertThat(reservation.getStatus()).isEqualTo(RELEASED);
        assertThat(reservation.getFailureReason()).isEqualTo(BOOKING_EXPIRED);
        verifyNoInteractions(seatRepository, outboxPublisher);
    }

    @Test
    @DisplayName("Ignores a payment event of an unknown booking")
    void ignoresPaymentOfUnknownBooking() {
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.empty());

        service.handlePayment(new BookingPaymentEvent(BOOKING_ID, true, AMOUNT));

        verifyNoInteractions(seatRepository, outboxPublisher);
    }

    @Test
    @DisplayName("Releases the expired reservations and reports how many")
    void releasesExpiredReservations() {
        SeatInventory seat = seat("A1", SeatStatus.LOCKED);
        when(reservationRepository.findExpiredForUpdate(any(), anyInt()))
                .thenReturn(List.of(SeatReservation.locked(booking("A1"))));
        when(seatRepository.findSeatsOfBookingsForUpdate(List.of(BOOKING_ID))).thenReturn(List.of(seat));

        assertThat(service.releaseExpiredReservations()).isEqualTo(1);

        assertThat(seat.isAvailable()).isTrue();
        verifyPublished(RELEASED, BOOKING_EXPIRED);
    }

    @Test
    @DisplayName("Does nothing when no reservation has expired")
    void nothingExpired() {
        when(reservationRepository.findExpiredForUpdate(any(), anyInt())).thenReturn(List.of());

        assertThat(service.releaseExpiredReservations()).isZero();

        verifyNoInteractions(seatRepository, outboxPublisher);
    }

    private void verifySavedAndPublished(SeatReservationStatus status, FailureReason reason) {
        var saved = ArgumentCaptor.forClass(SeatReservation.class);
        verify(reservationRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(status);
        assertThat(saved.getValue().getFailureReason()).isEqualTo(reason);
        verifyPublished(status, reason);
    }

    private void verifyPublished(SeatReservationStatus status, FailureReason reason) {
        verify(outboxPublisher).publish(SEAT_RESERVED_TOPIC, BOOKING_ID,
                new SeatReservationEvent(BOOKING_ID, status, AMOUNT, reason));
    }

    private static BookingCreatedEvent booking(String... seats) {
        return new BookingCreatedEvent(BOOKING_ID, "user", SHOW_ID, List.of(seats), AMOUNT,
                Instant.now().plusSeconds(60));
    }

    private static SeatInventory seat(String number, SeatStatus status) {
        return SeatInventory.builder()
                .showId(SHOW_ID)
                .seatNumber(number)
                .status(status)
                .currentBookingId(status == SeatStatus.AVAILABLE ? null : BOOKING_ID)
                .build();
    }
}
