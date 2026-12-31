package com.bigfito.inventory.adapter.in.web;

import com.bigfito.inventory.application.SeatQueryService;
import com.bigfito.inventory.application.ShowNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only API: the seats change through the events of the saga and the scheduled jobs, never from here.
 */
@RestController
@RequestMapping("/seat-inventory-service/shows")
@RequiredArgsConstructor
@Slf4j
public class ShowController {

    private final SeatQueryService seatQueryService;

    @GetMapping("/{showId}/seats")
    public ShowSeatsResponse seats(@PathVariable String showId) {
        return ShowSeatsResponse.of(showId, seatQueryService.seatsOf(showId));
    }

    @ExceptionHandler
    ProblemDetail handleShowNotFound(ShowNotFoundException exception) {
        log.info("Request rejected: {}", exception.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setProperty("errorCode", "SHOW_NOT_FOUND");
        return problem;
    }
}
