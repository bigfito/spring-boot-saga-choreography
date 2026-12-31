package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.application.InvalidSeatsException;
import com.bigfito.showcase.application.ServiceUnavailableException;
import com.bigfito.showcase.application.ShowNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

/**
 * Chooses the status of the known errors. Spring Boot shows any other with the same page.
 */
@ControllerAdvice
@Slf4j
public class ErrorPages {

    @ExceptionHandler({ShowNotFoundException.class, BookingNotFoundException.class})
    ModelAndView notFound(RuntimeException exception) {
        log.debug("Not found: {}", exception.getMessage());
        return page(HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(InvalidSeatsException.class)
    ModelAndView invalidSeats(InvalidSeatsException exception) {
        log.debug("Booking not requested: {}", exception.getMessage());
        return page(HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    ModelAndView serviceUnavailable(ServiceUnavailableException exception) {
        log.error("The page needs a service that is not available", exception);
        return page(HttpStatus.SERVICE_UNAVAILABLE)
                .addObject("unavailable", SagaView.css(exception.getParticipant()));
    }

    private static ModelAndView page(HttpStatus status) {
        return new ModelAndView("error", Map.of("status", status.value()), status);
    }
}
