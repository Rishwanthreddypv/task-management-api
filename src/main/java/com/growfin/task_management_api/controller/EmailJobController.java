// DAY 2 - Email Job Dashboard
// DAY 2 - Mini Project 3 - System Design
// Purpose: List email jobs by state and manually return a DEAD job to the queue.
package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.response.EmailJobResponse;
import com.growfin.task_management_api.enums.EmailJobStatus;
import com.growfin.task_management_api.service.EmailJobService;
import com.growfin.task_management_api.service.TaskService;
import org.springframework.http.HttpStatus;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/jobs")
public class EmailJobController {

    private final EmailJobService jobs;

    private final TaskService tasks;

    public EmailJobController(EmailJobService jobs, TaskService tasks) {
        this.jobs = jobs;
        this.tasks = tasks;
    }

    @GetMapping
    public List<EmailJobResponse> list(@RequestParam(defaultValue = "DEAD") EmailJobStatus status) {
        return jobs.list(status);
    }

    // DAY 2 - Email Job Dashboard
    @GetMapping("/all")
    public List<EmailJobResponse> listAll() {
        return jobs.listAll();
    }

    @PostMapping("/demo")
    @ResponseStatus(HttpStatus.CREATED)
    public List<Long> generateDemoJobs(@RequestParam @Positive long userId) {
        return tasks.createDemoJobs(userId);
    }

    @PostMapping("/{id}/retry")
    public EmailJobResponse retry(@PathVariable @Positive long id) {
        return jobs.retry(id);
    }
}
