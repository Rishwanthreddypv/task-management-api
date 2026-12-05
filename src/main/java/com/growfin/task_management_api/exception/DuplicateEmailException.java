package com.growfin.task_management_api.exception;

public class DuplicateEmailException
        extends RuntimeException {

    public DuplicateEmailException(String message) {
        super(message);
    }
}