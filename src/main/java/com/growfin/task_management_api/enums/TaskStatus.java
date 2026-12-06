package com.growfin.task_management_api.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.growfin.task_management_api.exception
        .InvalidTaskStatusException;

public enum TaskStatus {

    PENDING,
    IN_PROGRESS,
    COMPLETED;

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static TaskStatus fromValue(String value) {

        for (TaskStatus status : values()) {

            if (status.name().equals(value)) {
                return status;
            }
        }

        throw new InvalidTaskStatusException(
                "Invalid status. Allowed values are: "
                + "PENDING, IN_PROGRESS, COMPLETED"
        );
    }
}