// DAY 2 - Mini Project 3 - System Design
// Purpose: Expose saved job details for the worker and dead-letter demonstration.
package com.growfin.task_management_api.dto.response;

import com.growfin.task_management_api.enums.EmailJobStatus;
import java.time.Instant;

public record EmailJobResponse(
        long id, long taskId, String recipient, String subject, String body,
        EmailJobStatus status, int attempts, Instant nextAttemptAt, Instant createdAt) {
}
