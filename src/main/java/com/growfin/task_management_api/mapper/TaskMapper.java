package com.growfin.task_management_api.mapper;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.enums.TaskStatus;
import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;

import org.springframework.stereotype.Component;

@Component
public class TaskMapper {

    public Task toEntity(TaskRequest request, User user) {

        Task task = new Task();

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());

        if (request.getStatus() == null) {
            task.setStatus(TaskStatus.PENDING);
        } else {
            task.setStatus(request.getStatus());
        }

        task.setUser(user);

        return task;
    }

    public TaskResponse toResponse(Task task) {

        return new TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getUser().getId()
        );
    }

    public void updateEntity(Task task,
                             TaskRequest request,
                             User user) {

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());

        if (request.getStatus() == null) {
            task.setStatus(TaskStatus.PENDING);
        } else {
            task.setStatus(request.getStatus());
        }

        task.setUser(user);
    }
}