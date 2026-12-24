// DAY 2 - Mini Project 3 - System Design
// Purpose: Return meaningful HTTP errors for the new Day 2 request rules.
package com.growfin.task_management_api.exception;

import org.springframework.http.HttpStatus;

public class Day2RequestException extends RuntimeException {
    private final HttpStatus status;

    public Day2RequestException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
