package com.growfin.task_management_api.mapper;

import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.enums.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class TaskMapperTest {
    private final TaskMapper mapper = new TaskMapper();
    private User user;
    private TaskRequest request;
    private final LocalDate date = LocalDate.of(2026, 12, 20);

    @BeforeEach
    void setUp() {
        user = new User("Rahul", "rahul@gmail.com");
        user.setId(1L);
        request = new TaskRequest();
        request.setTitle("Learn testing");
        request.setDescription("Write tests");
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setDueDate(date);
        request.setUserId(1L);
    }

    // Test 028: To Entity With Valid Request Should Map All Fields.
    @Test
    void toEntity_WithValidRequest_ShouldMapAllFields() {
        Task result = mapper.toEntity(request, user);
        assertAll(
            () -> assertNull(result.getId()),
            () -> assertEquals("Learn testing", result.getTitle()),
            () -> assertEquals("Write tests", result.getDescription()),
            () -> assertEquals(TaskStatus.IN_PROGRESS, result.getStatus()),
            () -> assertEquals(date, result.getDueDate()),
            () -> assertSame(user, result.getUser())
        );
    }

    // Test 029: To Entity With Null Status Should Default To Pending.
    @Test
    void toEntity_WithNullStatus_ShouldDefaultToPending() {
        request.setStatus(null);
        request.setDescription(null);
        Task result = mapper.toEntity(request, user);
        assertEquals(TaskStatus.PENDING, result.getStatus());
        assertNull(result.getDescription());
    }

    // Test 030: To Response Should Map All Fields.
    @Test
    void toResponse_ShouldMapAllFields() {
        Task task = new Task("Learn testing", "Write tests", TaskStatus.COMPLETED, date, user);
        task.setId(10L);
        TaskResponse result = mapper.toResponse(task);
        assertAll(
            () -> assertEquals(10L, result.getId()),
            () -> assertEquals("Learn testing", result.getTitle()),
            () -> assertEquals("Write tests", result.getDescription()),
            () -> assertEquals(TaskStatus.COMPLETED, result.getStatus()),
            () -> assertEquals(date, result.getDueDate()),
            () -> assertEquals(1L, result.getUserId())
        );
    }

    // Test 031: Replace all editable task fields and owner while retaining task ID.
    @Test
    void updateEntity_ShouldReplaceEditableFields() {
        Task task = new Task("Old", "Old description", TaskStatus.PENDING, date.minusDays(1), user);
        task.setId(10L);
        User newUser = new User("Arun", "arun@gmail.com");
        newUser.setId(2L);
        request.setUserId(2L);
        mapper.updateEntity(task, request, newUser);
        assertAll(
            () -> assertEquals(10L, task.getId()),
            () -> assertEquals("Learn testing", task.getTitle()),
            () -> assertEquals("Write tests", task.getDescription()),
            () -> assertEquals(TaskStatus.IN_PROGRESS, task.getStatus()),
            () -> assertEquals(date, task.getDueDate()),
            () -> assertSame(newUser, task.getUser())
        );
    }

    // Test 032: Update Entity With Null Status Should Default To Pending.
    @Test
    void updateEntity_WithNullStatus_ShouldDefaultToPending() {
        Task task = new Task("Old", "Old description", TaskStatus.COMPLETED, date, user);
        request.setStatus(null);
        request.setDescription(null);
        mapper.updateEntity(task, request, user);
        assertEquals(TaskStatus.PENDING, task.getStatus());
        assertNull(task.getDescription());
    }

}
