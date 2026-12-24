// DAY 2 - Modified for Mini Project 3
// Changes: Accept an optional UUID idempotency key and return cursor-based task pages.
package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.dto.response.TaskPageResponse;
import com.growfin.task_management_api.exception.Day2RequestException;
import org.springframework.http.HttpStatus;
import com.growfin.task_management_api.service.TaskService;
import com.growfin.task_management_api.enums.TaskStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {

        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody TaskRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String rawKey,
            @AuthenticationPrincipal Jwt jwt) {

        // DAY 2 - Idempotency
        UUID key = parseKey(rawKey);
        TaskResponse response = key == null
                ? taskService.createTask(request)
                : taskService.createTask(request, Long.parseLong(jwt.getSubject()), key);

        return ResponseEntity
                .created(URI.create("/api/tasks/" + response.getId()))
                .body(response);
    }

    // DAY 2 - Idempotency
    private UUID parseKey(String rawKey) {
        if (rawKey == null) {
            return null;
        }
        try {
            UUID key = UUID.fromString(rawKey);
            if (!key.toString().equalsIgnoreCase(rawKey)) {
                throw new IllegalArgumentException();
            }
            return key;
        } catch (IllegalArgumentException ex) {
            throw new Day2RequestException(HttpStatus.BAD_REQUEST, "Idempotency-Key must be a valid UUID");
        }
    }

    // DAY 2 - Cursor Pagination
    @GetMapping
    public ResponseEntity<TaskPageResponse> getAllTasks(

            @RequestParam(required = false)
            TaskStatus status,

            @RequestParam(required = false)
            @Positive(message = "User ID must be positive")
            Long userId,
            @RequestParam(required = false) String limit,
            @RequestParam(required = false) String after) {

        return ResponseEntity.ok(
                taskService.getTaskPage(status, userId, limit, after)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable
            @Positive(message = "Task ID must be positive")
            Long id) {

        return ResponseEntity.ok(taskService.getTaskById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable
            @Positive(message = "Task ID must be positive")
            Long id,
            @Valid @RequestBody TaskRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                taskService.updateTask(id, request, Long.valueOf(jwt.getSubject()))
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable
            @Positive(message = "Task ID must be positive")
            Long id,
            @AuthenticationPrincipal Jwt jwt) {

        taskService.deleteTask(id, Long.valueOf(jwt.getSubject()));

        return ResponseEntity.noContent().build();
    }
}