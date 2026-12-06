package com.growfin.task_management_api.exception;

public class InvalidTaskStatusException
        extends RuntimeException {

    public InvalidTaskStatusException(String message) {
        super(message);
    }
}