package com.growfin.task_management_api.dto.response;
import com.growfin.task_management_api.enums.TaskStatus;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
class TaskResponseTest {

    // Test 104: No Argument Constructor Should Initialize Empty Response.
    @Test
    void noArgumentConstructor_ShouldInitializeEmptyResponse() {
        TaskResponse response = new TaskResponse();
        assertNull(response.getId());
        assertNull(response.getTitle());
        assertNull(response.getDescription());
        assertNull(response.getStatus());
        assertNull(response.getDueDate());
        assertNull(response.getUserId());
    }

    // Test 105: Setters And Getters Should Store And Retrieve Values.
    @Test
    void settersAndGetters_ShouldStoreAndRetrieveValues() {
        TaskResponse response = new TaskResponse();
        LocalDate dueDate = LocalDate.of(2026, 12, 25);
        response.setId(20L);
        response.setTitle("Updated Task");
        response.setDescription("Finish Mini Project 2");
        response.setStatus(TaskStatus.COMPLETED);
        response.setDueDate(dueDate);
        response.setUserId(2L);
        assertEquals(20L, response.getId());
        assertEquals("Updated Task", response.getTitle());
        assertEquals(
                "Finish Mini Project 2",
                response.getDescription()
        );
        assertEquals(TaskStatus.COMPLETED, response.getStatus());
        assertEquals(dueDate, response.getDueDate());
        assertEquals(2L, response.getUserId());
    }
}
