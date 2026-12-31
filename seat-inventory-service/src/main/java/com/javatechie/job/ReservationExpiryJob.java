package com.javatechie.job;

import com.javatechie.service.SeatInventoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import static com.javatechie.service.SeatInventoryService.EXPIRY_BATCH_SIZE;

/**
 * Releases the seats of the bookings nobody paid in time. Several instances can run it at once.
 */
@Component
@Slf4j
public class ReservationExpiryJob {

    private final SeatInventoryService seatInventoryService;

    public ReservationExpiryJob(SeatInventoryService seatInventoryService) {
        this.seatInventoryService = seatInventoryService;
    }

    /** Each batch is its own transaction. A full batch means there may be more reservations waiting. */
    @Scheduled(fixedDelayString = "${app.reservation.expiry-check-interval}")
    public void releaseExpiredReservations() {
        int released;
        do {
            released = seatInventoryService.releaseExpiredReservations();
            if (released > 0) {
                log.info("Released {} expired reservations", released);
            }
        } while (released == EXPIRY_BATCH_SIZE);
    }
}
