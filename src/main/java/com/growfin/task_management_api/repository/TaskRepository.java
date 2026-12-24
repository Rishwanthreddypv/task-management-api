// DAY 2 - Modified for Mini Project 3
// Changes: Add a bounded cursor query while retaining existing repository methods.
package com.growfin.task_management_api.repository;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.enums.TaskStatus;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository
        extends JpaRepository<Task, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Task t where t.id = :id")
    Optional<Task> findByIdForUpdate(@Param("id") Long id);

    // DAY 2 - Cursor Pagination
    @Query("""
            SELECT t FROM Task t
            WHERE (:status IS NULL OR t.status = :status)
              AND (:userId IS NULL OR t.user.id = :userId)
              AND (:after IS NULL OR t.id < :after)
            ORDER BY t.id DESC
            """)
    List<Task> findTaskPage(@Param("status") TaskStatus status,
                            @Param("userId") Long userId,
                            @Param("after") Long after, Limit limit);

    boolean existsByUser_Id(Long userId); // Used when deleting a user to check if they have any tasks 

    List<Task> findByStatus(TaskStatus status); 

    List<Task> findByUser_Id(Long userId);

    List<Task> findByStatusAndUser_Id(
            TaskStatus status, Long userId);
}