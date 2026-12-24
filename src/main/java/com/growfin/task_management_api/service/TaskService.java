// DAY 2 - Email Job Dashboard
// DAY 2 - Modified for Mini Project 3
// Changes: Atomically create tasks, outbox jobs and idempotency results; add cursor pagination.
package com.growfin.task_management_api.service;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;

import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.dto.response.TaskPageResponse;

import com.growfin.task_management_api.enums.TaskStatus;

import com.growfin.task_management_api.repository.TaskRepository;
import com.growfin.task_management_api.repository.IdempotencyRepository;
import com.growfin.task_management_api.repository.EmailJobRepository;
import com.growfin.task_management_api.query.TaskQuery;

import com.growfin.task_management_api.mapper.TaskMapper;

import com.growfin.task_management_api.exception.ResourceNotFoundException;
import com.growfin.task_management_api.exception.Day2RequestException;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;
import java.util.UUID;
import java.util.HexFormat;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserLookup userLookup;
    private final TaskMapper taskMapper;
    private final IdempotencyRepository idempotency;
    private final EmailJobRepository emailJobs;
    private final JsonMapper json;

    public TaskService(TaskRepository taskRepository,
                       UserLookup userLookup,
                       TaskMapper taskMapper, IdempotencyRepository idempotency,
                       EmailJobRepository emailJobs, JsonMapper json) {

        this.taskRepository = taskRepository;
        this.userLookup = userLookup;
        this.taskMapper = taskMapper;
        this.idempotency = idempotency;
        this.emailJobs = emailJobs;
        this.json = json;
    }

    // DAY 2 - Idempotency and Transactional Outbox
    @Transactional
    public TaskResponse createTask(TaskRequest request, long authenticatedUserId, UUID key) {
        if (key == null) {
            return createTask(request);
        }

        String fingerprint = fingerprint(request);
        if (!idempotency.reserve(authenticatedUserId, key, fingerprint)) {
            var stored = idempotency.find(authenticatedUserId, key);
            if (!stored.fingerprint().equals(fingerprint)) {
                throw new Day2RequestException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Idempotency key already used with a different request");
            }
            // Return the saved response even if the task was subsequently edited or deleted.
            return json.readValue(stored.responseJson(), TaskResponse.class);
        }

        TaskResponse response = createTask(request);
        idempotency.saveResult(authenticatedUserId, key, json.writeValueAsString(response));
        return response;
    }

    // DAY 2 - Transactional Outbox
    // JDBC writes share this service's JPA transaction and roll back with the task.
    @Transactional
    public TaskResponse createTask(TaskRequest request) {
        return createTaskAndJob(request, null).task();
    }

    // DAY 2 - Email Job Dashboard: all five use the same transactional outbox path.
    @Transactional
    public List<Long> createDemoJobs(long userId) {
        List<Long> jobIds = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            TaskRequest request = new TaskRequest();
            request.setTitle("Email dashboard demo task " + i);
            request.setUserId(userId);
            request.setDueDate(LocalDate.now().plusDays(1));
            jobIds.add(createTaskAndJob(request, i > 3).jobId());
        }
        return jobIds;
    }

    private CreatedTask createTaskAndJob(TaskRequest request, Boolean demoForceFailure) {
        User user = userLookup.findUser(request.getUserId());
        Task task = taskMapper.toEntity(request, user);
        Task savedTask = taskRepository.save(task);
        long jobId = emailJobs.enqueue(savedTask.getId(), user.getEmail(),
                savedTask.getTitle(), demoForceFailure);
        return new CreatedTask(taskMapper.toResponse(savedTask), jobId);
    }

    private record CreatedTask(TaskResponse task, long jobId) {
    }

    // DAY 2 - Idempotency
    private String fingerprint(TaskRequest request) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(json.writeValueAsBytes(request)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    // DAY 2 - Cursor Pagination
    @Transactional(readOnly = true)
    public TaskPageResponse getTaskPage(TaskStatus status, Long userId, String limitValue, String cursor) {
        int limit;
        Long after;
        try {
            long requestedLimit = limitValue == null ? 20 : Long.parseLong(limitValue);
            if (requestedLimit <= 0) {
                throw new NumberFormatException();
            }
            limit = (int) Math.min(100, requestedLimit);
            after = cursor == null ? null : Long.valueOf(cursor);
            if (after != null && (after <= 0 || !after.toString().equals(cursor))) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            throw new Day2RequestException(HttpStatus.BAD_REQUEST, "Limit and cursor must be positive integers");
        }

        if (userId != null) {
            userLookup.findUser(userId);
        }
        List<Task> tasks = new TaskQuery(status, userId)
                .executePage(taskRepository, after, limit + 1);
        boolean hasMore = tasks.size() > limit;
        List<TaskResponse> items = tasks.stream().limit(limit).map(taskMapper::toResponse).toList();
        String nextCursor = hasMore ? items.getLast().getId().toString() : null;
        return new TaskPageResponse(items, nextCursor);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks(
            TaskStatus status, Long userId) {

        if (userId != null) {
            userLookup.findUser(userId);
        }

        List<Task> tasks = new TaskQuery(status, userId)
                .execute(taskRepository);

        return tasks.stream()
                .map(taskMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id) {

        Task task = findTask(id);

        return taskMapper.toResponse(task);
    }

    @Transactional
    public TaskResponse updateTask(
            Long id, TaskRequest request, Long authenticatedUserId) {

        Task task = findOwnedTaskForUpdate(id, authenticatedUserId);

        User user = userLookup.findUser(request.getUserId());

        taskMapper.updateEntity(task, request, user);

        Task updatedTask = taskRepository.save(task);

        return taskMapper.toResponse(updatedTask);
    }

    @Transactional
    public void deleteTask(Long id, Long authenticatedUserId) {

        Task task = findOwnedTaskForUpdate(id, authenticatedUserId);

        taskRepository.delete(task);
    }

    // Lock the row until the transaction finishes to prevent a concurrent
    // reassignment between the ownership check and the write.
    private Task findOwnedTaskForUpdate(Long id, Long authenticatedUserId) {
        Task task = taskRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
        if (!task.getUser().getId().equals(authenticatedUserId)) {
            throw new AccessDeniedException("You can only modify your own tasks");
        }
        return task;
    }

    private Task findTask(Long id) {

        return taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with id: " + id
                        )
                );
    }
}
