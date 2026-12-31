package com.javatechie.service;

import com.javatechie.entity.SeatInventory;
import com.javatechie.entity.SeatReservation;
import com.javatechie.events.BookingCreatedEvent;
import com.javatechie.events.BookingPaymentEvent;
import com.javatechie.events.FailureReason;
import com.javatechie.outbox.OutboxPublisher;
import com.javatechie.repository.SeatInventoryRepository;
import com.javatechie.repository.SeatReservationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.javatechie.common.KafkaConfigProperties.SEAT_RESERVED_TOPIC;

/**
 * Owns the outcome of the saga. Each method changes the seats, the reservation and the outbox in one transaction,
 * and can be called again with the same event without side effects.
 */
@Service
@Slf4j
public class SeatInventoryService {

    /** Most reservations released in one transaction, to keep it short. */
    public static final int EXPIRY_BATCH_SIZE = 50;

    private final SeatInventoryRepository seatRepository;
    private final SeatReservationRepository reservationRepository;
    private final OutboxPublisher outboxPublisher;

    public SeatInventoryService(SeatInventoryRepository seatRepository,
                                SeatReservationRepository reservationRepository,
                                OutboxPublisher outboxPublisher) {
        this.seatRepository = seatRepository;
        this.reservationRepository = reservationRepository;
        this.outboxPublisher = outboxPublisher;
    }

    /**
     * Locks every seat of the booking, or none of them, and announces the result.
     */
    @Transactional
    public void handleBooking(BookingCreatedEvent event) {
        if (reservationRepository.existsById(event.bookingId())) {
            log.info("Booking {} was already processed, ignoring the duplicate", event.bookingId());
            return;
        }
        SeatReservation reservation = reserveSeats(event);
        reservationRepository.save(reservation);
        publish(reservation);
    }

    /**
     * Sells the locked seats if the booking was paid, or gives them back if it was declined.
     */
    @Transactional
    public void handlePayment(BookingPaymentEvent event) {
        Optional<SeatReservation> found = reservationRepository.findForUpdate(event.bookingId());
        if (found.isEmpty()) {
            log.warn("Payment event for unknown booking {}, ignoring it", event.bookingId());
            return;
        }
        SeatReservation reservation = found.get();
        if (!reservation.isLocked()) {
            log.info("Booking {} is already {}, ignoring the payment event (paid: {})",
                    event.bookingId(), reservation.getStatus(), event.paymentCompleted());
            return;
        }
        applyPayment(reservation, event.paymentCompleted());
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
        List<String> bookingIds = expired.stream().map(SeatReservation::getBookingId).toList();
        // One query for the whole batch: going booking by booking would lock the seats out of order.
        seatRepository.findSeatsOfBookingsForUpdate(bookingIds).forEach(SeatInventory::release);
        expired.forEach(reservation -> {
            reservation.release(FailureReason.BOOKING_EXPIRED);
            publish(reservation);
        });
        return expired.size();
    }

    private SeatReservation reserveSeats(BookingCreatedEvent event) {
        if (!event.expiresAt().isAfter(Instant.now())) {
            return SeatReservation.rejected(event, FailureReason.BOOKING_EXPIRED);
        }
        Set<String> requestedSeats = new HashSet<>(event.seatIds());
        List<SeatInventory> seats = seatRepository.findSeatsForUpdate(event.showId(), requestedSeats);
        if (!allAvailable(requestedSeats, seats)) {
            return SeatReservation.rejected(event, FailureReason.SEATS_UNAVAILABLE);
        }
        seats.forEach(seat -> seat.lockFor(event.bookingId()));
        return SeatReservation.locked(event);
    }

    private boolean allAvailable(Set<String> requestedSeats, List<SeatInventory> foundSeats) {
        // The number of seats is compared because a seat that does not exist is simply missing from the list.
        return !requestedSeats.isEmpty()
                && foundSeats.size() == requestedSeats.size()
                && foundSeats.stream().allMatch(SeatInventory::isAvailable);
    }

    private void applyPayment(SeatReservation reservation, boolean paid) {
        List<SeatInventory> seats = seatRepository.findSeatsOfBookingsForUpdate(List.of(reservation.getBookingId()));
        if (paid) {
            seats.forEach(SeatInventory::reserve);
            reservation.confirm();
        } else {
            seats.forEach(SeatInventory::release);
            reservation.release(FailureReason.PAYMENT_DECLINED);
        }
    }

    private void publish(SeatReservation reservation) {
        outboxPublisher.publish(SEAT_RESERVED_TOPIC, reservation.getBookingId(), reservation.toEvent());
        log.info("Reservation of booking {} is {} (reason: {})",
                reservation.getBookingId(), reservation.getStatus(), reservation.getFailureReason());
    }
}
