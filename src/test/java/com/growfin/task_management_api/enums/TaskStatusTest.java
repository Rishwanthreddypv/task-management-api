package com.growfin.task_management_api.enums;

import com.growfin.task_management_api.exception.InvalidTaskStatusException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class TaskStatusTest {
    // Test 036: From Value With Supported Status Should Return Enum.
    @ParameterizedTest
    @EnumSource(TaskStatus.class) //converts supported strings into enum constants and rejects unsupported inputs
    void fromValue_WithSupportedStatus_ShouldReturnEnum(TaskStatus status) {
        assertSame(status, TaskStatus.fromValue(status.name()));
    }

    // Test 037: From Value With Unsupported Status Should Throw Exception.
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"pending", "UNKNOWN", " PENDING "})
    void fromValue_WithUnsupportedStatus_ShouldThrowException(String input) {
        InvalidTaskStatusException ex = assertThrows(InvalidTaskStatusException.class,
                () -> TaskStatus.fromValue(input));
        assertEquals("Invalid status. Allowed values are: PENDING, IN_PROGRESS, COMPLETED", ex.getMessage());
    }
}
