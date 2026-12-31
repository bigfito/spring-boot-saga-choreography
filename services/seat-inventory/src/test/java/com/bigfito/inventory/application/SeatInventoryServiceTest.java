package com.bigfito.inventory.application;

import com.bigfito.inventory.application.port.SeatInventoryRepository;
import com.bigfito.inventory.application.port.SeatReservationEventPublisher;
import com.bigfito.inventory.application.port.SeatReservationRepository;
import com.bigfito.inventory.domain.ReservationFailureReason;
import com.bigfito.inventory.domain.ReservationStatus;
import com.bigfito.inventory.domain.SeatInventory;
import com.bigfito.inventory.domain.SeatReservation;
import com.bigfito.inventory.domain.SeatStatus;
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

import static com.bigfito.inventory.domain.ReservationFailureReason.BOOKING_EXPIRED;
import static com.bigfito.inventory.domain.ReservationFailureReason.PAYMENT_DECLINED;
import static com.bigfito.inventory.domain.ReservationFailureReason.SEATS_UNAVAILABLE;
import static com.bigfito.inventory.domain.ReservationStatus.CONFIRMED;
import static com.bigfito.inventory.domain.ReservationStatus.LOCKED;
import static com.bigfito.inventory.domain.ReservationStatus.REJECTED;
import static com.bigfito.inventory.domain.ReservationStatus.RELEASED;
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
    private SeatReservationEventPublisher eventPublisher;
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
        service.handleBooking(new ReserveSeatsCommand(BOOKING_ID, SHOW_ID, List.of("A1"), AMOUNT,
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
        verifyNoInteractions(seatRepository, eventPublisher);
    }

    @Test
    @DisplayName("Sells the seats when the booking is paid")
    void confirmsPaidBooking() {
        SeatReservation reservation = lockedReservation();
        SeatInventory seat = seat("A1", SeatStatus.LOCKED);
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.of(reservation));
        when(seatRepository.findSeatsOfBookingsForUpdate(List.of(BOOKING_ID))).thenReturn(List.of(seat));

        service.handlePayment(BOOKING_ID, true);

        assertThat(seat.getStatus()).isEqualTo(SeatStatus.RESERVED);
        assertThat(seat.getCurrentBookingId()).isEqualTo(BOOKING_ID);
        verifyPublished(CONFIRMED, null);
    }

    @Test
    @DisplayName("Gives the seats back when the payment is declined")
    void releasesDeclinedBooking() {
        SeatReservation reservation = lockedReservation();
        SeatInventory seat = seat("A1", SeatStatus.LOCKED);
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.of(reservation));
        when(seatRepository.findSeatsOfBookingsForUpdate(List.of(BOOKING_ID))).thenReturn(List.of(seat));

        service.handlePayment(BOOKING_ID, false);

        assertThat(seat.isAvailable()).isTrue();
        assertThat(seat.getCurrentBookingId()).isNull();
        verifyPublished(RELEASED, PAYMENT_DECLINED);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Ignores a payment event when the reservation is no longer locked")
    void ignoresPaymentOfFinishedReservation(boolean paid) {
        SeatReservation reservation = lockedReservation();
        reservation.release(BOOKING_EXPIRED);
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.of(reservation));

        service.handlePayment(BOOKING_ID, paid);

        assertThat(reservation.getStatus()).isEqualTo(RELEASED);
        assertThat(reservation.getFailureReason()).isEqualTo(BOOKING_EXPIRED);
        verifyNoInteractions(seatRepository, eventPublisher);
    }

    @Test
    @DisplayName("Ignores a payment event of an unknown booking")
    void ignoresPaymentOfUnknownBooking() {
        when(reservationRepository.findForUpdate(BOOKING_ID)).thenReturn(Optional.empty());

        service.handlePayment(BOOKING_ID, true);

        verifyNoInteractions(seatRepository, eventPublisher);
    }

    @Test
    @DisplayName("Releases the expired reservations and reports how many")
    void releasesExpiredReservations() {
        SeatInventory seat = seat("A1", SeatStatus.LOCKED);
        when(reservationRepository.findExpiredForUpdate(any(), anyInt())).thenReturn(List.of(lockedReservation()));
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

        verifyNoInteractions(seatRepository, eventPublisher);
    }

    private void verifySavedAndPublished(ReservationStatus status, ReservationFailureReason reason) {
        var saved = ArgumentCaptor.forClass(SeatReservation.class);
        verify(reservationRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(status);
        assertThat(saved.getValue().getFailureReason()).isEqualTo(reason);
        verify(eventPublisher).publish(saved.getValue());
    }

    private void verifyPublished(ReservationStatus status, ReservationFailureReason reason) {
        var published = ArgumentCaptor.forClass(SeatReservation.class);
        verify(eventPublisher).publish(published.capture());
        assertThat(published.getValue())
                .returns(BOOKING_ID, SeatReservation::getBookingId)
                .returns(AMOUNT, SeatReservation::getAmount)
                .returns(status, SeatReservation::getStatus)
                .returns(reason, SeatReservation::getFailureReason);
    }

    private static ReserveSeatsCommand booking(String... seats) {
        return new ReserveSeatsCommand(BOOKING_ID, SHOW_ID, List.of(seats), AMOUNT, Instant.now().plusSeconds(60));
    }

    private static SeatReservation lockedReservation() {
        return SeatReservation.locked(BOOKING_ID, SHOW_ID, AMOUNT, Instant.now().plusSeconds(60));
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
