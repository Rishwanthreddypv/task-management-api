package com.growfin.task_management_api.repository;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.enums.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository
        extends JpaRepository<Task, Long> {

    boolean existsByUser_Id(Long userId); // Used when deleting a user to check if they have any tasks 

    List<Task> findByStatus(TaskStatus status); 

    List<Task> findByUser_Id(Long userId);

    List<Task> findByStatusAndUser_Id(
            TaskStatus status, Long userId);
}