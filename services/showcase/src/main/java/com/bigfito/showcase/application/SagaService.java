package com.bigfito.showcase.application;

import com.bigfito.showcase.application.port.BookingGateway;
import com.bigfito.showcase.application.port.OutageSimulator;
import com.bigfito.showcase.application.port.SagaRepository;
import com.bigfito.showcase.application.port.SeatInventory;
import com.bigfito.showcase.application.port.ShowRepository;
import com.bigfito.showcase.domain.Saga;
import com.bigfito.showcase.domain.SagaEntry;
import com.bigfito.showcase.domain.SagaMessage;
import com.bigfito.showcase.domain.SagaStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Starts sagas for the visitors and writes down each step, as the events of the real services arrive.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SagaService {

    private final ShowRepository showRepository;
    private final SeatInventory seatInventory;
    private final SagaRepository sagaRepository;
    private final BookingGateway bookingGateway;
    private final OutageSimulator outageSimulator;
    private final SeatPrice seatPrice;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Requests a real booking.
     *
     * @return id of the booking
     */
    public String book(BookSeatsCommand command) {
        long amount = priceOf(command);
        String bookingId = bookingGateway.book(command.showId(), command.seatIds(), amount);
        update(bookingId, saga -> saga.withBooking(command.showId(), command.seatIds(), amount).follow()
                .with(new SagaEntry(SagaStep.BOOKING_CREATED, null)));
        log.info("Visitor booked {} of {} for {}: booking {}", command.seatIds(), command.showId(), amount, bookingId);
        return bookingId;
    }

    /**
     * Prepares a saga in which payment-service does not answer. No service takes part in it.
     *
     * @return id of the simulated booking
     */
    public String simulateOutage(BookSeatsCommand command) {
        long amount = priceOf(command);
        String bookingId = UUID.randomUUID().toString();
        List<SagaEntry> entries = outageSimulator.play(bookingId, command.showId(), command.seatIds(), amount);
        update(bookingId, saga -> Saga.simulated(bookingId, command.showId(), command.seatIds(), amount, entries));
        log.info("Visitor started the simulated outage {}", bookingId);
        return bookingId;
    }

    /** Finds a saga because a visitor wants to see it. */
    public Optional<Saga> findForVisitor(String bookingId) {
        return sagaRepository.findById(bookingId).filter(Saga::isKnown)
                .map(saga -> saga.followed() ? saga : sagaRepository.update(bookingId, Saga::follow));
    }

    public void bookingCreated(String bookingId, String showId, List<String> seatIds, long amount,
                               SagaMessage message) {
        update(bookingId, saga -> saga.withBooking(showId, seatIds, amount)
                .with(new SagaEntry(SagaStep.BOOKING_CREATED, message)));
    }

    public void stepTaken(String bookingId, SagaStep step, SagaMessage message) {
        update(bookingId, saga -> saga.with(new SagaEntry(step, message)));
    }

    /**
     * Asks booking-service how the decided sagas ended. It is the only step without an event.
     */
    public void closeDecidedSagas() {
        for (Saga saga : sagaRepository.findFollowedWaitingForBooking()) {
            try {
                close(saga.bookingId(), bookingGateway.outcomeOf(saga.bookingId()));
            } catch (ServiceUnavailableException e) {
                log.warn("Outcome of booking {} is not available, it will be asked again: {}",
                        saga.bookingId(), e.getMessage());
                return;
            }
        }
    }

    private void close(String bookingId, BookingOutcome outcome) {
        switch (outcome) {
            case CONFIRMED -> stepTaken(bookingId, SagaStep.BOOKING_CONFIRMED, null);
            case FAILED -> stepTaken(bookingId, SagaStep.BOOKING_FAILED, null);
            case PENDING -> log.debug("Booking {} has not received its outcome yet", bookingId);
        }
    }

    private void update(String bookingId, UnaryOperator<Saga> change) {
        eventPublisher.publishEvent(new SagaChanged(sagaRepository.update(bookingId, change)));
    }

    private long priceOf(BookSeatsCommand command) {
        if (showRepository.findById(command.showId()).isEmpty()) {
            throw new ShowNotFoundException(command.showId());
        }
        // Only that they exist: whether they are free is for the saga to decide.
        if (command.seatIds().isEmpty() || !seatInventory.seatsOf(command.showId()).containsAll(command.seatIds())) {
            throw new InvalidSeatsException(command.seatIds());
        }
        return seatPrice.of(command.seatIds().size());
    }
}
