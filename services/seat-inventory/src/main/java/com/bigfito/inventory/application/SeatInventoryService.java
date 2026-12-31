package com.bigfito.inventory.application;

import com.bigfito.inventory.application.port.SeatRepository;
import com.bigfito.inventory.application.port.SeatReservationEventPublisher;
import com.bigfito.inventory.application.port.SeatReservationRepository;
import com.bigfito.inventory.domain.ReservationFailureReason;
import com.bigfito.inventory.domain.Seat;
import com.bigfito.inventory.domain.SeatReservation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Owns the outcome of the saga. Each method changes the seats, the reservation and the outbox in one transaction,
 * and can be called again with the same input without side effects.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SeatInventoryService {

    /** Most reservations released in one transaction, to keep it short. */
    public static final int EXPIRY_BATCH_SIZE = 50;

    private final SeatRepository seatRepository;
    private final SeatReservationRepository reservationRepository;
    private final SeatReservationEventPublisher eventPublisher;

    /**
     * Locks every seat of the booking, or none of them, and announces the result.
     */
    @Transactional
    public void holdSeats(ReserveSeatsCommand command) {
        if (reservationRepository.existsById(command.bookingId())) {
            log.info("Booking {} was already processed, ignoring the duplicate", command.bookingId());
            return;
        }
        SeatReservation reservation = lockSeats(command);
        reservationRepository.save(reservation);
        publish(reservation);
    }

    /**
     * Sells the locked seats if the booking was paid, or gives them back if it was declined.
     */
    @Transactional
    public void completeReservation(UUID bookingId, boolean paid) {
        Optional<SeatReservation> found = reservationRepository.findForUpdate(bookingId);
        if (found.isEmpty()) {
            log.warn("Payment event for unknown booking {}, ignoring it", bookingId);
            return;
        }
        SeatReservation reservation = found.get();
        if (!reservation.isLocked()) {
            log.info("Booking {} is already {}, ignoring the payment event (paid: {})",
                    bookingId, reservation.getStatus(), paid);
            return;
        }
        sellOrReleaseSeats(reservation, paid);
        publish(reservation);
    }

    /**
     * Gives back the seats of the bookings that were not paid in time, up to {@link #EXPIRY_BATCH_SIZE} bookings.
     *
     * @return number of reservations released
     */
    @Transactional
    public int releaseExpiredReservations() {
        List<SeatReservation> expired = reservationRepository.findExpiredForUpdate(Instant.now(), EXPIRY_BATCH_SIZE);
        if (expired.isEmpty()) {
            return 0;
        }
        List<UUID> bookingIds = expired.stream().map(SeatReservation::getBookingId).toList();
        // One query for the whole batch: going booking by booking would lock the seats out of order.
        seatRepository.findSeatsOfBookingsForUpdate(bookingIds).forEach(Seat::release);
        expired.forEach(reservation -> {
            reservation.release(ReservationFailureReason.BOOKING_EXPIRED);
            publish(reservation);
        });
        return expired.size();
    }

    private SeatReservation lockSeats(ReserveSeatsCommand command) {
        if (!command.expiresAt().isAfter(Instant.now())) {
            return rejected(command, ReservationFailureReason.BOOKING_EXPIRED);
        }
        Set<String> requestedSeats = new HashSet<>(command.seatNumbers());
        List<Seat> seats = seatRepository.findSeatsForUpdate(command.showId(), requestedSeats);
        if (!allAvailable(requestedSeats, seats)) {
            return rejected(command, ReservationFailureReason.SEATS_UNAVAILABLE);
        }
        seats.forEach(seat -> seat.lockFor(command.bookingId()));
        return SeatReservation.locked(command.bookingId(), command.showId(), command.amount(), command.expiresAt());
    }

    private static SeatReservation rejected(ReserveSeatsCommand command, ReservationFailureReason reason) {
        return SeatReservation.rejected(command.bookingId(), command.showId(), command.amount(), command.expiresAt(),
                reason);
    }

    private boolean allAvailable(Set<String> requestedSeats, List<Seat> foundSeats) {
        // The number of seats is compared because a seat that does not exist is simply missing from the list.
        return !requestedSeats.isEmpty()
                && foundSeats.size() == requestedSeats.size()
                && foundSeats.stream().allMatch(Seat::isAvailable);
    }

    private void sellOrReleaseSeats(SeatReservation reservation, boolean paid) {
        List<Seat> seats = seatRepository.findSeatsOfBookingsForUpdate(List.of(reservation.getBookingId()));
        if (paid) {
            seats.forEach(Seat::reserve);
            reservation.confirm();
        } else {
            seats.forEach(Seat::release);
            reservation.release(ReservationFailureReason.PAYMENT_DECLINED);
        }
    }

    private void publish(SeatReservation reservation) {
        eventPublisher.publish(reservation);
        log.info("Reservation of booking {} is {} (reason: {})",
                reservation.getBookingId(), reservation.getStatus(), reservation.getFailureReason());
    }
}
