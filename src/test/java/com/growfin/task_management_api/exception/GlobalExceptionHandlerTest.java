package com.growfin.task_management_api.exception;

import com.growfin.task_management_api.dto.response.ErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest("GET", "/api/tasks/1");
    }

    private void assertError(ResponseEntity<ErrorResponse> result, int code, String message) {
        assertEquals(code, result.getStatusCode().value());
        ErrorResponse body = result.getBody();
        assertNotNull(body);
        assertEquals(code, body.getStatus());
        assertEquals(message, body.getMessage());
        assertEquals("/api/tasks/1", body.getPath());
        assertNotNull(body.getTimestamp());
        assertNotNull(body.getError());
    }

    // Test 071: Handle Bad Request With Direct Invalid Status Should Return400.
    @Test
    void handleBadRequest_WithDirectInvalidStatus_ShouldReturn400() {
        var result = handler.handleBadRequest(new InvalidTaskStatusException("invalid"), request);
        assertError(result, 400, "Invalid status. Allowed values are: PENDING, IN_PROGRESS, COMPLETED");
    }

    // Test 072: Handle Bad Request With Nested Invalid Status Should Return400.
    @Test
    void handleBadRequest_WithNestedInvalidStatus_ShouldReturn400() {
        var cause = new IllegalArgumentException("wrapper", new InvalidTaskStatusException("invalid"));
        var exception = new HttpMessageNotReadableException("invalid JSON", cause, mock(HttpInputMessage.class));
        assertError(handler.handleBadRequest(exception, request), 400,
                "Invalid status. Allowed values are: PENDING, IN_PROGRESS, COMPLETED");
    }

    // Test 073: Handle Bad Request With Other Nested Cause Should Return Generic400.
    @Test
    void handleBadRequest_WithOtherNestedCause_ShouldReturnGeneric400() {
        var exception = new HttpMessageNotReadableException("invalid JSON", new IllegalArgumentException("bad date"),
                mock(HttpInputMessage.class));
        assertError(handler.handleBadRequest(exception, request), 400, "Invalid or malformed request body");
    }

    // Test 074: Handle Bad Request With Unclassified Exception Should Return Generic400.
    @Test
    void handleBadRequest_WithUnclassifiedException_ShouldReturnGeneric400() {
        assertError(handler.handleBadRequest(new IllegalArgumentException("private detail"), request),
                400, "Invalid or malformed request body");
    }

    // Test 075: Handle Parameter Validation With Server Error Should Return500.
    @Test
    void handleParameterValidation_WithServerError_ShouldReturn500() {
        HandlerMethodValidationException exception = mock(HandlerMethodValidationException.class);
        when(exception.getStatusCode()).thenReturn(HttpStatus.INTERNAL_SERVER_ERROR);
        assertError(handler.handleParameterValidation(exception, request), 500, "An unexpected error occurred");
    }

    // Test 076: Handle Parameter Validation With Client Error Should Return400.
    @Test
    void handleParameterValidation_WithClientError_ShouldReturn400() {
        HandlerMethodValidationException exception = mock(HandlerMethodValidationException.class);
        when(exception.getStatusCode()).thenReturn(HttpStatus.BAD_REQUEST);
        assertError(handler.handleParameterValidation(exception, request), 400, "Invalid request parameters");
    }

    // Test 077: Handle Unexpected Error With Framework Client Error Should Preserve Status.
    @Test
    void handleUnexpectedError_WithFrameworkClientError_ShouldPreserveStatus() {
        var exception = new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED, "private detail");
        var result = handler.handleUnexpectedError(exception, request);
        assertError(result, 405, "Request could not be processed");
        assertEquals("Method Not Allowed", result.getBody().getError());
    }

    // Test 078: Handle Unexpected Error With Framework Server Error Should Preserve Status.
    @Test
    void handleUnexpectedError_WithFrameworkServerError_ShouldPreserveStatus() {
        var exception = new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "private detail");
        var result = handler.handleUnexpectedError(exception, request);
        assertError(result, 503, "An unexpected error occurred");
        assertEquals("Service Unavailable", result.getBody().getError());
    }

    // Test 079: Handle Unexpected Error With Unknown Status Should Use Fallback Reason.
    @Test
    void handleUnexpectedError_WithUnknownStatus_ShouldUseFallbackReason() {
        var exception = new ResponseStatusException(HttpStatusCode.valueOf(499), "private detail");
        var result = handler.handleUnexpectedError(exception, request);
        assertError(result, 499, "Request could not be processed");
        assertEquals("Request failed", result.getBody().getError());
    }

    // Test 080: Handle Unexpected Error With Runtime Exception Should Return Safe500.
    @Test
    void handleUnexpectedError_WithRuntimeException_ShouldReturnSafe500() {
        assertError(handler.handleUnexpectedError(new IllegalStateException("private detail"), request),
                500, "An unexpected error occurred");
    }
}
