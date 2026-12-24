// DAY 2 - Mini Project 3 - System Design
// Purpose: Poll at most ten jobs, retry failures and recover abandoned claims.
package com.growfin.task_management_api.service;

import com.growfin.task_management_api.dto.request.EmailMessage;
import com.growfin.task_management_api.dto.response.EmailJobResponse;
import com.growfin.task_management_api.enums.EmailJobStatus;
import com.growfin.task_management_api.repository.EmailJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@Profile("gateway & !prod")
public class EmailJobWorker {

    private static final Logger log = LoggerFactory.getLogger(EmailJobWorker.class);
    private final EmailJobRepository jobs;
    private final JsonMapper json;
    private final URI provider;
    private final Duration requestTimeout;
    private final long leaseSeconds;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();

    public EmailJobWorker(EmailJobRepository jobs, JsonMapper json,
                          @Value("${mock.url}") String provider,
                          @Value("${mock.delay-ms}") long delayMs) {
        this.jobs = jobs;
        this.json = json;
        this.provider = URI.create(provider);
        this.requestTimeout = Duration.ofMillis(Math.max(10000, Math.addExact(delayMs, 5000)));
        this.leaseSeconds = requestTimeout.toSeconds() + 30;
    }

    @Scheduled(fixedDelay = 1000)
    public void poll() {
        // A fixed cutoff prevents jobs rescheduled during this poll from being selected again.
        Instant cutoff = Instant.now();
        for (int i = 0; i < 10; i++) {
            UUID claimToken = UUID.randomUUID();
            EmailJobResponse job = jobs.claimNext(cutoff, claimToken, leaseSeconds);
            if (job == null) {
                return;
            }
            if (!process(job, claimToken)) {
                return;
            }
        }
        log.info("Email poll reached the 10-job batch limit; remaining work waits for the next poll");
    }

    // No database transaction spans this potentially slow HTTP call.
    private boolean process(EmailJobResponse job, UUID claimToken) {
        int attempt = job.attempts() + 1;
        HttpRequest request = HttpRequest.newBuilder(provider)
                .timeout(requestTimeout)
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", Long.toString(job.id()))
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(
                        new EmailMessage(job.recipient(), job.subject(), job.body()))))
                .build();

        int status;
        try {
            status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            // Leave the claim for recovery if the worker is interrupted.
            log.info("Job {} attempt {} interrupted; claim will expire", job.id(), attempt);
            return false;
        } catch (IOException ex) {
            log.warn("Job {} attempt {} HTTP failure: {}", job.id(), attempt, ex.getClass().getSimpleName());
            retry(job, claimToken, attempt);
            return true;
        }

        if (status >= 200 && status < 300) {
            if (jobs.markDone(job.id(), claimToken)) {
                log.info("Job {} attempt {} delivery succeeded, status DONE", job.id(), attempt);
            } else {
                log.warn("Job {} claim expired before completion", job.id());
            }
        } else {
            log.warn("Job {} attempt {} delivery failed (HTTP {})", job.id(), attempt, status);
            retry(job, claimToken, attempt);
        }
        return true;
    }

    private void retry(EmailJobResponse job, UUID token, int attempt) {
        EmailJobStatus status = attempt >= 5 ? EmailJobStatus.DEAD : EmailJobStatus.PENDING;
        Instant next = Instant.now();
        if (status == EmailJobStatus.PENDING) {
            next = next.plusSeconds(1L << attempt);
        }
        if (jobs.markFailed(job.id(), token, attempt, status, next)) {
            if (status == EmailJobStatus.DEAD) {
                log.warn("Job {} attempt {} failed, final status DEAD", job.id(), attempt);
            } else {
                log.warn("Job {} attempt {} failed, next retry at {}", job.id(), attempt, next);
            }
        } else {
            log.warn("Job {} claim expired before retry update", job.id());
        }
    }
}
