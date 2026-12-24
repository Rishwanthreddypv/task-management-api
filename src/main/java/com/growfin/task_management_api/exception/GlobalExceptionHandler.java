// DAY 2 - Modified for Mini Project 3
// Changes: Map Day 2 input and idempotency conflicts to the existing JSON error format.
package com.growfin.task_management_api.exception;

import com.growfin.task_management_api.dto.response.ErrorResponse;
import com.growfin.task_management_api.enums.TaskStatus;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String STATUS_MESSAGE =
            "Invalid status. Allowed values are: "
            + "PENDING, IN_PROGRESS, COMPLETED";


    // Handler 1
    // 404 - Resource not found
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request) {

        log.warn("Resource not found: " + request.getRequestURI(), ex);

        return buildResponse(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request
        );
    }


    // Handler 2
    // 409 - Duplicate email and other conflicts
    @ExceptionHandler({
            DuplicateEmailException.class,
            ConflictException.class,
            DataIntegrityViolationException.class
    })
    public ResponseEntity<ErrorResponse> handleConflict(
            RuntimeException ex,
            HttpServletRequest request) {

        log.warn("Conflict: " + request.getRequestURI());

        String message = ex.getMessage();

        if (ex instanceof DataIntegrityViolationException) {
            message = "Operation violates a database constraint";
        }

        return buildResponse(
                HttpStatus.CONFLICT,
                message,
                request
        );
    }


    // Handler 3
    // 400 - Request DTO validation
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        // Binding exceptions may include rejected password values.
        log.warn("DTO validation failed: " + request.getRequestURI());

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(
                        error.getField(),
                        error.getDefaultMessage()
                ));

        ErrorResponse response = new ErrorResponse(
                400,
                "Bad Request",
                "Validation failed",
                request.getRequestURI()
        );

        response.setFieldErrors(errors);

        return ResponseEntity.badRequest().body(response);
    }


    // Handler 4
    // 400 - Invalid input, status or JSON
    @ExceptionHandler({
            InvalidTaskStatusException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequest(
            Exception ex,
            HttpServletRequest request) {

        log.warn("Invalid request: " + request.getRequestURI());

        String message = "Invalid or malformed request body";

        if (ex instanceof InvalidTaskStatusException) {

            message = STATUS_MESSAGE;

        } else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {

            if (mismatch.getRequiredType() == TaskStatus.class) {

                message = STATUS_MESSAGE;

            } else {

                message = "Invalid value for parameter: "
                        + mismatch.getName();
            }

        } else if (ex instanceof HttpMessageNotReadableException) {

            Throwable cause = ex.getCause();

            while (cause != null) {

                if (cause instanceof InvalidTaskStatusException) {

                    message = STATUS_MESSAGE;
                    break;
                }

                cause = cause.getCause();
            }
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                message,
                request
        );
    }


// Handler 5
// Handles method parameter validation, including
// path variables, query parameters and nested DTO fields.

@ExceptionHandler(HandlerMethodValidationException.class)
public ResponseEntity<ErrorResponse> handleParameterValidation(
        HandlerMethodValidationException ex,
        HttpServletRequest request) {

    // Return-value validation failure is a server-side error.
    if (ex.getStatusCode().is5xxServerError()) {

        log.error("Return value validation failed: "
                + request.getRequestURI(), ex);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred",
                request
        );
    }

    log.warn("Parameter validation failed: " + request.getRequestURI());

    // Collect validation errors from nested DTO objects.
    Map<String, String> errors = new HashMap<>();

    ex.getBeanResults().forEach(result ->
            result.getFieldErrors().forEach(error ->
                    errors.put(
                            error.getField(),
                            error.getDefaultMessage()
                    )
            )
    );

    // If the request body contains invalid fields,
    // return the same field-level error format as Handler 3.
    if (!errors.isEmpty()) {

        ErrorResponse response = new ErrorResponse(
                400,
                "Bad Request",
                "Validation failed",
                request.getRequestURI()
        );

        response.setFieldErrors(errors);

        return ResponseEntity.badRequest().body(response);
    }

    // Preserve existing behaviour for invalid path
    // variables and query parameters.
    return buildResponse(
            HttpStatus.BAD_REQUEST,
            "Invalid request parameters",
            request
    );
}
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(
            BadCredentialsException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid credentials", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    // DAY 2 - Idempotency and Cursor Pagination
    @ExceptionHandler(Day2RequestException.class)
    public ResponseEntity<ErrorResponse> handleDay2Request(
            Day2RequestException ex, HttpServletRequest request) {
        return buildResponse(ex.getStatus(), ex.getMessage(), request);
    }

    // Handler 6
    // Framework errors and unexpected errors
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedError(
            Exception ex,
            HttpServletRequest request) {

        if (ex instanceof org.springframework.web.ErrorResponse error) {

            int code = error.getStatusCode().value();

            if (code >= 500) {

                log.error("Framework server error: "
                        + request.getRequestURI(), ex);

            } else {

                log.warn("Framework request error: "
                        + request.getRequestURI(), ex);
            }

            HttpStatus status = HttpStatus.resolve(code);

            ErrorResponse response = new ErrorResponse(
                    code,
                    status != null
                            ? status.getReasonPhrase()
                            : "Request failed",
                    code >= 500
                            ? "An unexpected error occurred"
                            : "Request could not be processed",
                    request.getRequestURI()
            );

            return ResponseEntity.status(code)
                    .headers(error.getHeaders())
                    .body(response);
        }

        log.error("Unexpected error: "
                + request.getRequestURI(), ex);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred",
                request
        );
    }


    // Common error response builder
    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String message,
            HttpServletRequest request) {

        ErrorResponse response = new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(response);
    }
}