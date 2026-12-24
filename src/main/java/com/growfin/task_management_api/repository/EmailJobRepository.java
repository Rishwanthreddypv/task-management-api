// DAY 2 - Email Job Dashboard
// DAY 2 - Mini Project 3 - System Design
// Purpose: Persist outbox jobs, claim eligible work and update the retry lifecycle.
package com.growfin.task_management_api.repository;

import com.growfin.task_management_api.dto.response.EmailJobResponse;
import com.growfin.task_management_api.enums.EmailJobStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class EmailJobRepository {

    private static final RowMapper<EmailJobResponse> JOB_MAPPER = (rs, row) ->
            new EmailJobResponse(rs.getLong("id"), rs.getLong("task_id"),
                    rs.getString("recipient"), rs.getString("subject"), rs.getString("body"),
                    EmailJobStatus.valueOf(rs.getString("status")), rs.getInt("attempts"),
                    rs.getTimestamp("next_attempt_at").toInstant(),
                    rs.getTimestamp("created_at").toInstant());

    private final JdbcTemplate jdbc;

    public EmailJobRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // DAY 2 - Email Job Dashboard: null retains the normal provider settings.
    public long enqueue(long taskId, String recipient, String title, Boolean demoForceFailure) {
        return jdbc.queryForObject("""
                INSERT INTO email_jobs (task_id, recipient, subject, body, demo_force_failure)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """, Long.class, taskId, recipient, "New Task Assigned",
                "You have been assigned a new task: " + title, demoForceFailure);
    }

    public List<EmailJobResponse> findAll() {
        return jdbc.query("SELECT * FROM email_jobs ORDER BY id DESC", JOB_MAPPER);
    }

    // The provider reads the persisted demo condition using the worker's stable job ID.
    public Boolean findDemoFailure(long jobId) {
        List<Boolean> conditions = jdbc.query(
                "SELECT demo_force_failure FROM email_jobs WHERE id = ?",
                (rs, row) -> rs.getObject("demo_force_failure", Boolean.class), jobId);
        return conditions.isEmpty() ? null : conditions.getFirst();
    }

    // This short atomic statement claims a row and releases its lock on commit.
    // An abandoned PROCESSING job becomes eligible once its lease expires.
    public EmailJobResponse claimNext(Instant cutoff, UUID claimToken, long leaseSeconds) {
        List<EmailJobResponse> jobs = jdbc.query("""
                WITH candidate AS (
                    SELECT id FROM email_jobs
                    WHERE (status = 'PENDING' AND next_attempt_at <= ?)
                       OR (status = 'PROCESSING' AND claimed_until <= ?)
                    ORDER BY next_attempt_at, id
                    LIMIT 1 FOR UPDATE SKIP LOCKED
                )
                UPDATE email_jobs j
                SET status = 'PROCESSING', claim_token = ?,
                    claimed_until = clock_timestamp() + (? * interval '1 second')
                FROM candidate WHERE j.id = candidate.id
                RETURNING j.*
                """, JOB_MAPPER, Timestamp.from(cutoff), Timestamp.from(cutoff),
                claimToken, leaseSeconds);
        return jobs.isEmpty() ? null : jobs.getFirst();
    }

    public boolean markDone(long id, UUID claimToken) {
        return jdbc.update("""
                UPDATE email_jobs SET status = 'DONE', claim_token = NULL, claimed_until = NULL
                WHERE id = ? AND status = 'PROCESSING' AND claim_token = ?
                """, id, claimToken) == 1;
    }

    public boolean markFailed(long id, UUID claimToken, int attempts,
                              EmailJobStatus status, Instant nextAttemptAt) {
        return jdbc.update("""
                UPDATE email_jobs
                SET status = ?, attempts = ?, next_attempt_at = ?,
                    claim_token = NULL, claimed_until = NULL
                WHERE id = ? AND status = 'PROCESSING' AND claim_token = ?
                """, status.name(), attempts, Timestamp.from(nextAttemptAt), id, claimToken) == 1;
    }

    public List<EmailJobResponse> findByStatus(EmailJobStatus status) {
        return jdbc.query("""
                SELECT * FROM email_jobs WHERE status = ? ORDER BY id DESC
                """, JOB_MAPPER, status.name());
    }

    public Optional<EmailJobResponse> requeueDeadJob(long id) {
        List<EmailJobResponse> updated = jdbc.query("""
                UPDATE email_jobs SET status = 'PENDING', attempts = 0,
                    next_attempt_at = clock_timestamp(), claim_token = NULL, claimed_until = NULL,
                    demo_force_failure = CASE WHEN demo_force_failure IS NOT NULL THEN FALSE ELSE NULL END
                WHERE id = ? AND status = 'DEAD' RETURNING *
                """, JOB_MAPPER, id);
        return updated.stream().findFirst();
    }

    public boolean existsById(long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM email_jobs WHERE id = ?)", Boolean.class, id));
    }
}
