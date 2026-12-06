package com.growfin.task_management_api.service;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;

import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.enums.TaskStatus;
import com.growfin.task_management_api.repository.TaskRepository;
import com.growfin.task_management_api.repository.UserRepository;

import com.growfin.task_management_api.mapper.TaskMapper;
import com.growfin.task_management_api.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final TaskMapper taskMapper;

    private static final Logger log =
            LoggerFactory.getLogger(TaskService.class);

    public TaskService(TaskRepository taskRepository,
                       UserRepository userRepository,
                       TaskMapper taskMapper) {

        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.taskMapper = taskMapper;
    }

    @Transactional
    public TaskResponse createTask(TaskRequest request) {

        User user = findUser(request.getUserId());

        Task task = taskMapper.toEntity(request, user);

        Task savedTask = taskRepository.save(task);

        log.info("Task created with id={}", savedTask.getId());

        return taskMapper.toResponse(savedTask);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getAllTasks(
            TaskStatus status, Long userId) {

        List<Task> tasks;

        if (userId != null) {
            findUser(userId);
        }

        if (status != null && userId != null) {

            tasks = taskRepository
                    .findByStatusAndUser_Id(status, userId);

        } else if (status != null) {

            tasks = taskRepository.findByStatus(status);

        } else if (userId != null) {

            tasks = taskRepository.findByUser_Id(userId);

        } else {

            tasks = taskRepository.findAll();
        }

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
    public TaskResponse updateTask(Long id, TaskRequest request) {

        Task task = findTask(id);

        User user = findUser(request.getUserId());

        taskMapper.updateEntity(task, request, user);

        Task updatedTask = taskRepository.save(task);

        log.info("Task updated with id={}", id);

        return taskMapper.toResponse(updatedTask);
    }

    @Transactional
    public void deleteTask(Long id) {

        Task task = findTask(id);

        taskRepository.delete(task);

        log.info("Task deleted with id={}", id);
    }

    private Task findTask(Long id) {

        return taskRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task not found with id: " + id
                        )
                );
    }

    private User findUser(Long id) {

        return userRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with id: " + id
                        )
                );
    }
}