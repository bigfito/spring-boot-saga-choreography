package com.bigfito.inventory.adapter.in.scheduler;

import com.bigfito.inventory.application.SeatInventoryService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.bigfito.inventory.application.SeatInventoryService.EXPIRY_BATCH_SIZE;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationExpiryJobTest {

    @Mock
    private SeatInventoryService seatInventoryService;
    @InjectMocks
    private ReservationExpiryJob job;

    @Test
    @DisplayName("Keeps going while the batches are full")
    void repeatsUntilABatchIsNotFull() {
        when(seatInventoryService.releaseExpiredReservations()).thenReturn(EXPIRY_BATCH_SIZE, EXPIRY_BATCH_SIZE, 3);

        job.releaseExpiredReservations();

        verify(seatInventoryService, times(3)).releaseExpiredReservations();
    }

    @Test
    @DisplayName("Asks only once when nothing has expired")
    void stopsWhenNothingExpired() {
        when(seatInventoryService.releaseExpiredReservations()).thenReturn(0);

        job.releaseExpiredReservations();

        verify(seatInventoryService).releaseExpiredReservations();
    }
}
