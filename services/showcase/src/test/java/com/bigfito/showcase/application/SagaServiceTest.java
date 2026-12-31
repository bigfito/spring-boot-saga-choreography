package com.bigfito.showcase.application;

import com.bigfito.showcase.application.port.BookingGateway;
import com.bigfito.showcase.application.port.OutageSimulator;
import com.bigfito.showcase.application.port.SagaRepository;
import com.bigfito.showcase.application.port.SeatInventory;
import com.bigfito.showcase.application.port.ShowRepository;
import com.bigfito.showcase.domain.Participant;
import com.bigfito.showcase.domain.Saga;
import com.bigfito.showcase.domain.SagaEntry;
import com.bigfito.showcase.domain.SagaStep;
import com.bigfito.showcase.domain.SeatMap;
import com.bigfito.showcase.domain.SeatStatus;
import com.bigfito.showcase.domain.Show;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SagaServiceTest {

    private static final String BOOKING_ID = "b-1";
    private static final Show SHOW = new Show("SHOW_101", "Film", 1);
    private static final SeatMap SEATS = new SeatMap(Map.of("A1", SeatStatus.FREE, "A2", SeatStatus.SOLD));

    @Mock
    private ShowRepository showRepository;
    @Mock
    private SeatInventory seatInventory;
    @Mock
    private SagaRepository sagaRepository;
    @Mock
    private BookingGateway bookingGateway;
    @Mock
    private OutageSimulator outageSimulator;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private SagaService service;

    @BeforeEach
    void setUp() {
        service = new SagaService(showRepository, seatInventory, sagaRepository, bookingGateway, outageSimulator,
                new SeatPrice(1000), eventPublisher);
        lenient().when(showRepository.findById("SHOW_101")).thenReturn(Optional.of(SHOW));
        lenient().when(seatInventory.seatsOf("SHOW_101")).thenReturn(SEATS);
        lenient().when(sagaRepository.update(anyString(), any())).thenAnswer(call ->
                call.<UnaryOperator<Saga>>getArgument(1).apply(Saga.unknown(call.getArgument(0))));
    }

    @Test
    @DisplayName("The amount is the price of the server for each different seat")
    void booksWithTheServerPrice() {
        when(bookingGateway.book("SHOW_101", List.of("A1", "A2"), 2000)).thenReturn(BOOKING_ID);

        String bookingId = service.book(new BookSeatsCommand("SHOW_101", List.of("A2", "A1", "A2")));

        assertThat(bookingId).isEqualTo(BOOKING_ID);
        Saga saga = publishedSaga();
        assertThat(saga.amount()).isEqualTo(2000);
        assertThat(saga.followed()).isTrue();
        assertThat(saga.includes(SagaStep.BOOKING_CREATED)).isTrue();
    }

    @Test
    void rejectsUnknownShow() {
        assertThatThrownBy(() -> service.book(new BookSeatsCommand("SHOW_999", List.of("A1"))))
                .isInstanceOf(ShowNotFoundException.class);
        verifyNoInteractions(bookingGateway);
    }

    @Test
    void rejectsSeatsOutsideTheShow() {
        assertThatThrownBy(() -> service.book(new BookSeatsCommand("SHOW_101", List.of("A1", "Z9"))))
                .isInstanceOf(InvalidSeatsException.class);
        verifyNoInteractions(bookingGateway);
    }

    @Test
    void rejectsNoSeats() {
        assertThatThrownBy(() -> service.book(new BookSeatsCommand("SHOW_101", null)))
                .isInstanceOf(InvalidSeatsException.class);
        verifyNoInteractions(bookingGateway);
    }

    @Test
    @DisplayName("The simulated outage never reaches the real services")
    void simulatesWithoutBooking() {
        when(outageSimulator.play(anyString(), eq("SHOW_101"), eq(List.of("A1")), eq(1000L)))
                .thenReturn(List.of(new SagaEntry(SagaStep.BOOKING_CREATED, null)));

        service.simulateOutage(new BookSeatsCommand("SHOW_101", List.of("A1")));

        assertThat(publishedSaga().simulated()).isTrue();
        verify(bookingGateway, never()).book(any(), any(), anyLong());
    }

    @ParameterizedTest
    @EnumSource(BookingOutcome.class)
    void closesTheSagaWithTheAnswerOfBooking(BookingOutcome outcome) {
        when(sagaRepository.findFollowedWaitingForBooking()).thenReturn(List.of(Saga.unknown(BOOKING_ID)));
        when(bookingGateway.outcomeOf(BOOKING_ID)).thenReturn(outcome);

        service.closeDecidedSagas();

        switch (outcome) {
            case CONFIRMED -> assertThat(publishedSaga().includes(SagaStep.BOOKING_CONFIRMED)).isTrue();
            case FAILED -> assertThat(publishedSaga().includes(SagaStep.BOOKING_FAILED)).isTrue();
            case PENDING -> verifyNoInteractions(eventPublisher);
        }
    }

    @Test
    @DisplayName("If booking-service is down, the outcome is asked again later")
    void survivesUnavailableBooking() {
        when(sagaRepository.findFollowedWaitingForBooking()).thenReturn(List.of(Saga.unknown(BOOKING_ID)));
        when(bookingGateway.outcomeOf(BOOKING_ID)).thenThrow(new ServiceUnavailableException(Participant.BOOKING, "down", null));

        service.closeDecidedSagas();

        verifyNoInteractions(eventPublisher);
    }

    @Test
    @DisplayName("A saga is not shown until its booking is known")
    void hidesIncompleteSaga() {
        when(sagaRepository.findById(BOOKING_ID)).thenReturn(Optional.of(Saga.unknown(BOOKING_ID)));

        assertThat(service.findForVisitor(BOOKING_ID)).isEmpty();
    }

    private Saga publishedSaga() {
        ArgumentCaptor<SagaChanged> event = ArgumentCaptor.forClass(SagaChanged.class);
        verify(eventPublisher).publishEvent(event.capture());
        return event.getValue().saga();
    }
}
