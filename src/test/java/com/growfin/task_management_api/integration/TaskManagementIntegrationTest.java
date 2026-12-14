package com.growfin.task_management_api.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.EntityManager;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskManagementIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private EntityManager entityManager; //Manage and synchronize JPA entities

    private static final String USERS = "/api/users";
    private static final String TASKS = "/api/tasks";

    private String userBody(String name, String email) {
        return """
                {"name":"%s","email":"%s"}
                """.formatted(name, email);
    }

    private String taskBody(String title, String status, long userId) {
        return """
                {"title":"%s","description":"Integration test","status":"%s",
                 "dueDate":"2026-12-25","userId":%d}
                """.formatted(title, status, userId);
    }

    // Flush pending SQL and detach entities so subsequent requests read PostgreSQL.
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private long idFromLocation(String location, String base) {
        assertNotNull(location);
        assertTrue(location.startsWith(base + "/"));
        return Long.parseLong(location.substring(base.length() + 1));
    }

    private long createUser(String email) throws Exception {
        String location = mvc.perform(post(USERS).contentType(MediaType.APPLICATION_JSON)
                        .content(userBody("Integration User", email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email.toLowerCase(java.util.Locale.ROOT)))
                .andReturn().getResponse().getHeader("Location");
        return idFromLocation(location, USERS);
    }

    private long createTask(String title, String status, long userId) throws Exception {
        String location = mvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody(title, status, userId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(userId))
                .andReturn().getResponse().getHeader("Location");
        return idFromLocation(location, TASKS);
    }

    // Test 107: Complete user CRUD lifecycle.
    @Test
    void userLifecycle_ShouldPersistUpdateAndDeleteUser() throws Exception {
        long id = createUser("lifecycle@gmail.com");
        flushAndClear();
        mvc.perform(get(USERS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Integration User"));
        mvc.perform(get(USERS)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem("lifecycle@gmail.com")));
        mvc.perform(put(USERS + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(userBody("Updated User", "updated@gmail.com")))
                .andExpect(status().isOk());
        flushAndClear();
        mvc.perform(get(USERS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated User"))
                .andExpect(jsonPath("$.email").value("updated@gmail.com"));
        mvc.perform(delete(USERS + "/{id}", id)).andExpect(status().isNoContent());
        flushAndClear();
        mvc.perform(get(USERS + "/{id}", id)).andExpect(status().isNotFound());
    }

    // Test 108: Complete task CRUD lifecycle.
    @Test
    void taskLifecycle_ShouldPersistUpdateAndDeleteTask() throws Exception {
        long userId = createUser("taskowner@gmail.com");
        long id = createTask("Original", "PENDING", userId);
        flushAndClear();
        mvc.perform(get(TASKS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Original"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(put(TASKS + "/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody("Updated", "COMPLETED", userId)))
                .andExpect(status().isOk());
        flushAndClear();
        mvc.perform(get(TASKS + "/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-25"))
                .andExpect(jsonPath("$.userId").value(userId));
        mvc.perform(delete(TASKS + "/{id}", id)).andExpect(status().isNoContent());
        flushAndClear();
        mvc.perform(get(TASKS + "/{id}", id)).andExpect(status().isNotFound());
    }

    // Test 109: Reject duplicate emails regardless of case.
    @Test
    void duplicateEmail_ShouldReturnConflict() throws Exception {
        createUser("duplicate@gmail.com");
        flushAndClear();
        mvc.perform(post(USERS).contentType(MediaType.APPLICATION_JSON)
                        .content(userBody("Duplicate", "DUPLICATE@GMAIL.COM")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email already exists"));
    }

    // Test 110: Filter persisted tasks by owner and status; verify nested endpoint.
    @Test
    void filterTasks_ShouldReturnOnlyMatchingTasks() throws Exception {
        long first = createUser("first@gmail.com");
        long second = createUser("second@gmail.com");
        createTask("Matching", "PENDING", first);
        createTask("Other status", "COMPLETED", first);
        createTask("Other owner", "PENDING", second);
        flushAndClear();
        mvc.perform(get(TASKS).param("status", "PENDING").param("userId", Long.toString(first)))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Matching"));
        mvc.perform(get(USERS + "/{id}/tasks", first)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].title", hasItem("Other status")));
    }

    // Test 111: Reject deletion of a user who owns a task.
    @Test
    void deleteUser_WithAssignedTask_ShouldReturnConflict() throws Exception {
        long userId = createUser("protected@gmail.com");
        createTask("Assigned", "PENDING", userId);
        flushAndClear();
        mvc.perform(delete(USERS + "/{id}", userId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot delete user with assigned tasks"));
        mvc.perform(get(USERS + "/{id}", userId)).andExpect(status().isOk());
    }

    // Test 112: Reject creation of a task for a nonexistent user.
    @Test
    void createTask_WithMissingUser_ShouldReturnNotFound() throws Exception {
        long id = createUser("missing@gmail.com");
        mvc.perform(delete(USERS + "/{id}", id)).andExpect(status().isNoContent());
        flushAndClear();
        mvc.perform(post(TASKS).contentType(MediaType.APPLICATION_JSON)
                        .content(taskBody("Invalid assignment", "PENDING", id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found with id: " + id));
    }
}
