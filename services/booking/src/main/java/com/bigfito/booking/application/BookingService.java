package com.bigfito.booking.application;

import com.bigfito.booking.application.port.BookingEventPublisher;
import com.bigfito.booking.application.port.BookingRepository;
import com.bigfito.booking.domain.Booking;
import com.bigfito.booking.domain.BookingFailureReason;
import com.bigfito.booking.domain.BookingStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Starts the saga of each booking and applies its outcome.
 */
@Service
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BookingEventPublisher bookingEventPublisher;
    private final Duration expiration;

    public BookingService(BookingRepository bookingRepository, BookingEventPublisher bookingEventPublisher,
                          BookingProperties properties) {
        this.bookingRepository = bookingRepository;
        this.bookingEventPublisher = bookingEventPublisher;
        this.expiration = properties.expiration();
    }

    /**
     * Stores the booking as PENDING together with the event that starts the saga.
     *
     * @return the PENDING booking: its outcome is known later, see {@link #findBooking(String)}
     */
    @Transactional
    public Booking bookSeats(BookSeatsCommand command) {
        Booking booking = bookingRepository.save(
                new Booking(command.showId(), command.userId(), command.seatIds(), command.amount(), expiration));
        bookingEventPublisher.publish(booking);
        log.info("Booking {} stored as PENDING until {}", booking.getBookingCode(), booking.getExpiresAt());
        return booking;
    }

    /**
     * @throws BookingNotFoundException if no booking has that reservation id
     */
    @Transactional(readOnly = true)
    public Booking findBooking(String reservationId) {
        return bookingRepository.findByBookingCode(reservationId)
                .orElseThrow(() -> new BookingNotFoundException(reservationId));
    }

    /**
     * Marks the booking as CONFIRMED if it is still PENDING. Safe to call more than once.
     */
    @Transactional
    public void confirmBooking(String bookingCode) {
        changeIfPending(bookingCode, BookingStatus.CONFIRMED, booking -> {
            booking.confirm();
            log.info("Booking {} confirmed", bookingCode);
        });
    }

    /**
     * Marks the booking as FAILED with the given reason if it is still PENDING. Safe to call more than once.
     */
    @Transactional
    public void failBooking(String bookingCode, BookingFailureReason reason) {
        changeIfPending(bookingCode, BookingStatus.FAILED, booking -> {
            booking.fail(reason);
            log.info("Booking {} failed: {}", bookingCode, reason);
        });
    }

    private void changeIfPending(String bookingCode, BookingStatus outcome, Consumer<Booking> change) {
        Optional<Booking> found = bookingRepository.findByBookingCode(bookingCode);
        if (found.isEmpty()) {
            log.warn("Outcome {} ignored: booking {} does not exist", outcome, bookingCode);
            return;
        }
        Booking booking = found.get();
        if (!booking.isPending()) {
            log.info("Outcome {} ignored: booking {} already finished as {}",
                    outcome, bookingCode, booking.getStatus());
            return;
        }
        change.accept(booking);
    }
}
