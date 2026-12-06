package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.service.TaskService;
import com.growfin.task_management_api.enums.TaskStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {

        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<TaskResponse> createTask(
            @Valid @RequestBody TaskRequest request) {

        TaskResponse response = taskService.createTask(request);

        return ResponseEntity
                .created(URI.create("/api/tasks/" + response.getId()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<TaskResponse>> getAllTasks(

            @RequestParam(required = false)
            TaskStatus status,

            @RequestParam(required = false)
            @Positive(message = "User ID must be positive")
            Long userId) {

        return ResponseEntity.ok(
                taskService.getAllTasks(status, userId)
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
            @Valid @RequestBody TaskRequest request) {

        return ResponseEntity.ok(
                taskService.updateTask(id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable
            @Positive(message = "Task ID must be positive")
            Long id) {

        taskService.deleteTask(id);

        return ResponseEntity.noContent().build();
    }
}