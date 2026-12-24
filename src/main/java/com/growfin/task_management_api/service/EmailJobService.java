// DAY 2 - Email Job Dashboard
// DAY 2 - Mini Project 3 - System Design
// Purpose: Apply dead-letter transition rules in the service layer.
package com.growfin.task_management_api.service;

import com.growfin.task_management_api.dto.response.EmailJobResponse;
import com.growfin.task_management_api.enums.EmailJobStatus;
import com.growfin.task_management_api.exception.ConflictException;
import com.growfin.task_management_api.exception.ResourceNotFoundException;
import com.growfin.task_management_api.repository.EmailJobRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmailJobService {

    private final EmailJobRepository jobs;

    public EmailJobService(EmailJobRepository jobs) {
        this.jobs = jobs;
    }

    public List<EmailJobResponse> list(EmailJobStatus status) {
        return jobs.findByStatus(status);
    }

    // DAY 2 - Email Job Dashboard: one list request for all live status counters.
    public List<EmailJobResponse> listAll() {
        return jobs.findAll();
    }

    public EmailJobResponse retry(long id) {
        // The conditional SQL update ensures two concurrent retries cannot both succeed.
        return jobs.requeueDeadJob(id).orElseThrow(() -> {
            if (!jobs.existsById(id)) {
                return new ResourceNotFoundException("Email job not found with id: " + id);
            }
            return new ConflictException("Only DEAD jobs can be retried");
        });
    }
}
