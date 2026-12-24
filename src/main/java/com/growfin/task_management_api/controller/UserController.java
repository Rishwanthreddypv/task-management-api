package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.request.UserRequest;
import com.growfin.task_management_api.dto.request.UserCreateRequest;
import com.growfin.task_management_api.dto.response.UserResponse;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.service.UserService;
import com.growfin.task_management_api.service.TaskService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final TaskService taskService;

    public UserController(UserService userService,
                          TaskService taskService) {

        this.userService = userService;
        this.taskService = taskService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody UserCreateRequest request) {

        UserResponse response = userService.createUser(request);

        return ResponseEntity
                .created(URI.create("/api/users/" + response.getId()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {

        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable
            @Positive(message = "User ID must be positive")
            Long id) {

        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable
            @Positive(message = "User ID must be positive")
            Long id,
            @Valid @RequestBody UserRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(
                userService.updateUser(id, request, Long.valueOf(jwt.getSubject()))
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable
            @Positive(message = "User ID must be positive")
            Long id,
            @AuthenticationPrincipal Jwt jwt) {

        userService.deleteUser(id, Long.valueOf(jwt.getSubject()));

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/tasks")
    public ResponseEntity<List<TaskResponse>> getUserTasks(
            @PathVariable
            @Positive(message = "User ID must be positive")
            Long id) {

        return ResponseEntity.ok(
                taskService.getAllTasks(null, id)
        );
    }
}