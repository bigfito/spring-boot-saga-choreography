package com.bigfito.booking.adapter.in.web;

import com.bigfito.booking.application.BookingNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;

/**
 * Turns every exception into an RFC 9457 response with an {@code errorCode} property.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String ERROR_CODE = "errorCode";

    /** Field of the request that is not valid and why. */
    record InvalidField(@Nullable String field, @Nullable String message) {

        static InvalidField from(FieldError error) {
            return new InvalidField(error.getField(), error.getDefaultMessage());
        }
    }

    @ExceptionHandler
    ProblemDetail handleBookingNotFound(BookingNotFoundException exception) {
        log.info("Request rejected: {}", exception.getMessage());
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), ErrorCode.BOOKING_NOT_FOUND);
    }

    @ExceptionHandler
    ProblemDetail handleUnexpected(Exception exception) {
        log.error("Unexpected error while processing the request", exception);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "The request could not be processed, try again later",
                ErrorCode.INTERNAL_ERROR);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<InvalidField> errors = exception.getFieldErrors().stream().map(InvalidField::from).toList();
        return validationFailed(exception, errors, headers, status, request);
    }

    private @Nullable ResponseEntity<Object> validationFailed(Exception exception, List<InvalidField> errors,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = problem(status, "Some fields are not valid", ErrorCode.VALIDATION_FAILED);
        problem.setProperty("errors", errors);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    /** Path variables and query parameters: the field is the name of the parameter. */
    @Override
    protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        List<InvalidField> errors = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new InvalidField(result.getMethodParameter().getParameterName(),
                                error.getDefaultMessage())))
                .toList();
        return validationFailed(exception, errors, headers, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = problem(status, "The request body is missing or is not valid JSON",
                ErrorCode.MALFORMED_REQUEST);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    /** Gives the errors that Spring detects (404, 405, 415...) the name of their HTTP status as error code. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(@Nullable Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (body instanceof ProblemDetail problem && !hasErrorCode(problem)) {
            problem.setProperty(ERROR_CODE, HttpStatus.valueOf(status.value()).name());
        }
        return super.createResponseEntity(body, headers, status, request);
    }

    private static boolean hasErrorCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey(ERROR_CODE);
    }

    private static ProblemDetail problem(HttpStatusCode status, String detail, ErrorCode errorCode) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty(ERROR_CODE, errorCode);
        return problem;
    }
}
