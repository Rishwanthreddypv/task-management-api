package com.growfin.task_management_api.service;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;

import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;

import com.growfin.task_management_api.enums.TaskStatus;

import com.growfin.task_management_api.repository.TaskRepository;
import com.growfin.task_management_api.query.TaskQuery;

import com.growfin.task_management_api.mapper.TaskMapper;

import com.growfin.task_management_api.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserLookup userLookup;
    private final TaskMapper taskMapper;

    public TaskService(TaskRepository taskRepository,
                       UserLookup userLookup,
                       TaskMapper taskMapper) {

        this.taskRepository = taskRepository;
        this.userLookup = userLookup;
        this.taskMapper = taskMapper;
    }

    @Transactional
    public TaskResponse createTask(TaskRequest request) {

        User user = userLookup.findUser(request.getUserId());

        Task task = taskMapper.toEntity(request, user);

        Task savedTask = taskRepository.save(task);

        return taskMapper.toResponse(savedTask);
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
            Long id, TaskRequest request) {

        Task task = findTask(id);

        User user = userLookup.findUser(request.getUserId());

        taskMapper.updateEntity(task, request, user);

        Task updatedTask = taskRepository.save(task);

        return taskMapper.toResponse(updatedTask);
    }

    @Transactional
    public void deleteTask(Long id) {

        Task task = findTask(id);

        taskRepository.delete(task);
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
