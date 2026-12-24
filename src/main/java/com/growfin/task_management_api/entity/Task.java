// DAY 2 - Modified for Mini Project 3
// Changes: Add the composite status and ID index for cursor filtering.
package com.growfin.task_management_api.entity;

import com.growfin.task_management_api.enums.TaskStatus;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(
    name = "tasks",
    indexes = {
        @Index(
            name = "idx_tasks_user_id",
            columnList = "user_id"
        ),
        @Index(
            name = "idx_tasks_status",
            columnList = "status"
        ),
        // DAY 2 - Cursor Pagination
        @Index(name = "idx_tasks_status_id", columnList = "status, id")
    }
)
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status = TaskStatus.PENDING;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    public Task() {
    }

    public Task(String title, String description,
                TaskStatus status, LocalDate dueDate,
                User user) {

        this.title = title;
        this.description = description;
        this.status = status;
        this.dueDate = dueDate;
        this.user = user;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }
}