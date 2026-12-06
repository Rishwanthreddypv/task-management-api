package com.growfin.task_management_api.exception;

import com.growfin.task_management_api.dto.response.ErrorResponse;
import com.growfin.task_management_api.enums.TaskStatus;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter
        .HttpMessageNotReadableException;

import org.springframework.web.bind
        .MethodArgumentNotValidException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation
        .MethodArgumentTypeMismatchException;

import org.springframework.web.method.annotation
        .HandlerMethodValidationException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String STATUS_MESSAGE =
            "Invalid status. Allowed values are: "
            + "PENDING, IN_PROGRESS, COMPLETED";


    // 404 - Resource not found
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request) {

        log.warn("Resource not found at {}", request.getRequestURI());

        return buildResponse(
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                request
        );
    }


    // 409 - Business rule conflict
    @ExceptionHandler({
            DuplicateEmailException.class,
            ConflictException.class
    })
    public ResponseEntity<ErrorResponse> handleConflict(
            RuntimeException ex,
            HttpServletRequest request) {

        log.warn("Business conflict at {}", request.getRequestURI());

        return buildResponse(
                HttpStatus.CONFLICT,
                ex.getMessage(),
                request
        );
    }


    // 400 - Request body validation
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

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


    // 400 - Path variable and query parameter validation
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleParameterValidation(
            HandlerMethodValidationException ex,
            HttpServletRequest request) {

        if (ex.getStatusCode().is5xxServerError()) {

            log.error("Return value validation failed", ex);

            return buildResponse(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "An unexpected error occurred",
                    request
            );
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "ID parameters must be positive numbers",
                request
        );
    }


    // 400 - Invalid parameter type
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        String message;

        if (ex.getRequiredType() == TaskStatus.class) {

            message = STATUS_MESSAGE;

        } else {

            message = "Invalid value for parameter: "
                    + ex.getName();
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                message,
                request
        );
    }


    // 400 - Invalid task status
    @ExceptionHandler(InvalidTaskStatusException.class)
    public ResponseEntity<ErrorResponse> handleInvalidStatus(
            InvalidTaskStatusException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                STATUS_MESSAGE,
                request
        );
    }


    // 400 - Malformed JSON or invalid request body
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleInvalidBody(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        Throwable cause = ex;

        while (cause != null) {

            if (cause instanceof InvalidTaskStatusException) {

                return buildResponse(
                        HttpStatus.BAD_REQUEST,
                        STATUS_MESSAGE,
                        request
                );
            }

            cause = cause.getCause();
        }

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid or malformed request body",
                request
        );
    }


    // 409 - Database constraint violations
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDatabaseConflict(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        log.warn("Database constraint violation at {}",
                request.getRequestURI());

        return buildResponse(
                HttpStatus.CONFLICT,
                "Operation violates a database constraint",
                request
        );
    }


    // Remaining framework errors and unexpected errors
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedError(
            Exception ex,
            HttpServletRequest request) {

        if (ex instanceof org.springframework.web.ErrorResponse
                frameworkError) {

            int statusCode =
                    frameworkError.getStatusCode().value();

            HttpStatus status = HttpStatus.resolve(statusCode);

            String error = status != null
                    ? status.getReasonPhrase()
                    : "Request failed";

            String message = switch (statusCode) {

                case 404 -> "Requested endpoint not found";

                case 405 -> "HTTP method not supported";

                case 415 -> "Content type not supported";

                default -> statusCode >= 500
                        ? "An unexpected error occurred"
                        : "Request could not be processed";
            };

            if (statusCode >= 500) {
                log.error("Framework error at {}",
                        request.getRequestURI(), ex);
            }

            ErrorResponse response = new ErrorResponse(
                    statusCode,
                    error,
                    message,
                    request.getRequestURI()
            );

            return ResponseEntity
                    .status(statusCode)
                    .headers(frameworkError.getHeaders())
                    .body(response);
        }

        log.error("Unexpected error at {}",
                request.getRequestURI(), ex);

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred",
                request
        );
    }


    // Common method to construct error responses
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