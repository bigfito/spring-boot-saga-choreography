package com.bigfito.booking.adapter.in.web;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

/**
 * Shape of the error responses in the API documentation. {@link GlobalExceptionHandler} builds the real ones.
 *
 * @param errorCode one of {@link ErrorCode}, or the name of the HTTP status in the errors that Spring detects
 * @param errors    only present when the error code is VALIDATION_FAILED
 */
@Schema(description = "Problem Details (RFC 9457) with an error code")
record ApiError(@Schema(requiredMode = REQUIRED, example = "Bad Request") String title,
                @Schema(requiredMode = REQUIRED, example = "400") int status,
                @Schema(requiredMode = REQUIRED, example = "Some fields are not valid") String detail,
                @Schema(requiredMode = REQUIRED, example = "VALIDATION_FAILED") String errorCode,
                @Schema(description = "Only with VALIDATION_FAILED: the fields that are not valid")
                List<GlobalExceptionHandler.InvalidField> errors) {
}
