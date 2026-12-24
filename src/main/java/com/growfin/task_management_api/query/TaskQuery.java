// DAY 2 - Modified for Mini Project 3
// Changes: Reuse the existing query object to apply filters to cursor pagination.
package com.growfin.task_management_api.query;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.enums.TaskStatus;
import com.growfin.task_management_api.repository.TaskRepository;

import java.util.List;
import org.springframework.data.domain.Limit;

/** Query Object: encapsulates the existing optional task filters. */
public class TaskQuery {

    private final TaskStatus status;
    private final Long userId;

    public TaskQuery(TaskStatus status, Long userId) {
        this.status = status;
        this.userId = userId;
    }

    // DAY 2 - Cursor Pagination
    public List<Task> executePage(TaskRepository repository, Long after, int limit) {
        return repository.findTaskPage(status, userId, after, Limit.of(limit));
    }

    public List<Task> execute(TaskRepository repository) {
        if (status != null && userId != null) {
            return repository.findByStatusAndUser_Id(status, userId);
        }
        if (status != null) {
            return repository.findByStatus(status);
        }
        if (userId != null) {
            return repository.findByUser_Id(userId);
        }
        return repository.findAll();
    }
}
