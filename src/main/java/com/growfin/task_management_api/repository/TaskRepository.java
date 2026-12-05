package com.growfin.task_management_api.repository;

import com.growfin.task_management_api.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TaskRepository
        extends JpaRepository<Task, Long> {

    boolean existsByUser_Id(Long userId);
}