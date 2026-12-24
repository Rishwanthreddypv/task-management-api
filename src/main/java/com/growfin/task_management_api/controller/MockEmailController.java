// DAY 2 - Email Job Dashboard
// DAY 2 - Mini Project 3 - System Design
// Purpose: Simulate a slow and unreliable email provider with durable duplicate protection.
package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.request.EmailMessage;
import com.growfin.task_management_api.repository.EmailJobRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@Profile("gateway & !prod")
@RequestMapping("/mock/email")
public class MockEmailController {

    private static final Logger log = LoggerFactory.getLogger(MockEmailController.class);
    private final JdbcTemplate jdbc;
    private final EmailJobRepository jobs;
    private final double failureRate;
    private final long delayMs;

    public MockEmailController(JdbcTemplate jdbc, EmailJobRepository jobs,
                               @Value("${mock.failure-rate}") double failureRate,
                               @Value("${mock.delay-ms}") long delayMs) {
        if (!Double.isFinite(failureRate) || failureRate < 0 || failureRate > 1 || delayMs < 0) {
            throw new IllegalArgumentException("Mock failure rate must be 0 to 1 and delay must be nonnegative");
        }
        this.jdbc = jdbc;
        this.jobs = jobs;
        this.failureRate = failureRate;
        this.delayMs = delayMs;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> send(
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 255) String key,
            @Valid @RequestBody EmailMessage message) throws InterruptedException {
        if (wasDelivered(key)) {
            return success();
        }

        // Simulates provider latency only; job retries use persisted timestamps.
        Thread.sleep(delayMs);

        if (shouldFail(key)) {
            if (wasDelivered(key)) {
                return success();
            }
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Simulated email delivery failure"));
        }

        int inserted = jdbc.update("""
                INSERT INTO email_deliveries (delivery_key, recipient, subject, body)
                VALUES (?, ?, ?, ?) ON CONFLICT (delivery_key) DO NOTHING
                """, key, message.to(), message.subject(), message.body());
        if (inserted == 1) {
            log.info("Simulated email delivered: key={}, to={}, subject={}",
                    key, message.to(), message.subject());
        }
        return success();
    }

    // DAY 2 - Email Job Dashboard: only persisted demo job IDs override the normal random rate.
    private boolean shouldFail(String key) {
        Boolean forcedFailure = null;
        try {
            long jobId = Long.parseLong(key);
            if (jobId > 0 && Long.toString(jobId).equals(key)) {
                forcedFailure = jobs.findDemoFailure(jobId);
            }
        } catch (NumberFormatException ignored) {
            // Manual mock-provider requests may use nonnumeric delivery keys.
        }
        return forcedFailure != null ? forcedFailure
                : ThreadLocalRandom.current().nextDouble() < failureRate;
    }

    private boolean wasDelivered(String key) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM email_deliveries WHERE delivery_key = ?)",
                Boolean.class, key));
    }

    private ResponseEntity<Map<String, String>> success() {
        return ResponseEntity.ok(Map.of("status", "DELIVERED"));
    }
}
