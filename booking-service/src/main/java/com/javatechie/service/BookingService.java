package com.javatechie.service;

import com.javatechie.config.BookingProperties;
import com.javatechie.entity.Booking;
import com.javatechie.events.SeatReservationEvent;
import com.javatechie.exception.BookingNotFoundException;
import com.javatechie.outbox.OutboxPublisher;
import com.javatechie.repository.BookingRepository;
import com.javatechie.request.BookingRequest;
import com.javatechie.response.BookingResponse;
import com.javatechie.utils.mapper.BookingRequestToEntityMapper;
import com.javatechie.utils.mapper.EntityToBookingCreatedEventMapper;
import com.javatechie.utils.mapper.EntityToBookingResponseMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

import static com.javatechie.common.KafkaConfigProperties.MOVIE_BOOKING_EVENTS_TOPIC;

/**
 * Starts the saga of each booking and applies its outcome.
 */
@Service
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final OutboxPublisher outboxPublisher;
    private final Duration expiration;

    public BookingService(BookingRepository bookingRepository, OutboxPublisher outboxPublisher,
                          BookingProperties properties) {
        this.bookingRepository = bookingRepository;
        this.outboxPublisher = outboxPublisher;
        this.expiration = properties.expiration();
    }

    /**
     * Stores the booking as PENDING together with the event that starts the saga.
     *
     * @return the PENDING booking: its outcome is known later, see {@link #findBooking(String)}
     */
    @Transactional
    public BookingResponse bookSeats(BookingRequest request) {
        Booking booking = bookingRepository.save(BookingRequestToEntityMapper.map(request, expiration));
        outboxPublisher.publish(MOVIE_BOOKING_EVENTS_TOPIC, booking.getBookingCode(),
                EntityToBookingCreatedEventMapper.map(booking));
        log.info("Booking {} stored as PENDING until {}", booking.getBookingCode(), booking.getExpiresAt());
        return EntityToBookingResponseMapper.map(booking);
    }

    /**
     * @throws BookingNotFoundException if no booking has that reservation id
     */
    @Transactional(readOnly = true)
    public BookingResponse findBooking(String reservationId) {
        return bookingRepository.findByBookingCode(reservationId)
                .map(EntityToBookingResponseMapper::map)
                .orElseThrow(() -> new BookingNotFoundException(reservationId));
    }

    /**
     * Applies the outcome of the saga. It is safe to receive the same event more than once: only PENDING
     * bookings change.
     */
    @Transactional
    public void applySeatReservation(SeatReservationEvent event) {
        bookingRepository.findByBookingCode(event.bookingId()).ifPresentOrElse(
                booking -> applyIfPending(booking, event),
                () -> log.warn("Event {} ignored: booking {} does not exist", event.status(), event.bookingId()));
    }

    private void applyIfPending(Booking booking, SeatReservationEvent event) {
        if (!booking.isPending()) {
            log.info("Event {} ignored: booking {} already finished as {}",
                    event.status(), booking.getBookingCode(), booking.getStatus());
            return;
        }
        switch (event.status()) {
            case LOCKED -> log.debug("Seats of booking {} are held, waiting for the payment", booking.getBookingCode());
            case CONFIRMED -> confirm(booking);
            case REJECTED, RELEASED -> fail(booking, event);
        }
    }

    private void confirm(Booking booking) {
        booking.confirm();
        log.info("Booking {} confirmed", booking.getBookingCode());
    }

    private void fail(Booking booking, SeatReservationEvent event) {
        booking.fail(event.reason());
        log.info("Booking {} failed: {}", booking.getBookingCode(), event.reason());
    }
}
