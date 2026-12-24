# DAY 2 - Mini Project 3 - System Design

<!-- DAY 2 - Email Job Dashboard -->

## 1. What changed

Day 2 retains the Spring Boot application, PostgreSQL, JWT authentication, task ownership rules and the existing NGINX 5 requests/second/IP gateway. The new features are idempotent task creation, cursor pages and an asynchronous PostgreSQL outbox.

```mermaid
flowchart LR
    Client -->|JWT, optional key| NGINX
    NGINX --> API[Task API]
    API --> Tx[One database transaction]
    Tx --> Tasks[(tasks)]
    Tx --> Keys[(idempotency_keys)]
    Tx --> Jobs[(email_jobs)]
    Jobs --> Worker[Scheduled worker]
    Worker -->|HTTP, job ID as key| Mock[Local mock email]
    Mock --> Receipts[(email_deliveries)]
    Worker -->|Update status| Jobs
```

## 2. Start locally (Windows PowerShell)

From the repository root, stop your previous Spring Boot instance normally using Ctrl+C in its terminal. PostgreSQL and NGINX can keep running.

```powershell
cd C:\Users\rishw\Downloads\task-management-api

$env:DB_URL = "jdbc:postgresql://localhost:5433/task_management_db"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USERNAME).GetNetworkCredential().Password

# Reuse the Day 1 key pair.
$env:JWT_PRIVATE_KEY_LOCATION = "file:" + (Resolve-Path keys/jwt-private.pem).Path.Replace('\', '/')
$env:JWT_PUBLIC_KEY_LOCATION = "file:" + (Resolve-Path keys/jwt-public.pem).Path.Replace('\', '/')

$env:MOCK_FAILURE_RATE = "0"
$env:MOCK_DELAY_MS = "3000"

mvn -B compile
mvn -B "-Dmaven.test.skip=true" package
java -jar target/task-management-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=gateway
```

Use your actual database URL. Existing data stays in place. Hibernate adds the composite task index and the existing SQL initializer creates the three Day 2 tables with CREATE TABLE IF NOT EXISTS. Hibernate's normal update policy remains enabled.

If RSA keys are missing, follow the existing README Section 28 to generate them once. Restarting with new failure/delay values reuses the same database and signing keys.

In another PowerShell window, if NGINX is stopped, start it from your existing installation.

```powershell
cd C:\nginx
.\nginx.exe -t
Start-Process .\nginx.exe -WindowStyle Hidden
curl.exe http://localhost:8080/actuator/health
```

Expected health response: `{"status":"UP"}`. The local backend listens on 127.0.0.1:8081. The mock provider is accessible only directly on the loopback backend. Existing NGINX routing and rate limiting are retained.

## 3. Postman preparation

Import `postman/task_management_api.postman_collection.json`. Set `baseUrl=http://localhost:8080`, two unique local demo emails and passwords. Run Day 1 folders 01?05 with a 350 ms request delay and Keep variable values selected; skip folder 07 cleanup. Existing users can instead log in and set their actual `userOneId` and `userTwoId`. Use a fresh accessToken (15-minute lifetime).

All Day 2 requests are in folder **08 - DAY 2 - System Design (manual review)**. Run the appropriate requests individually; the DEAD and retry requests depend on the failure demonstration.

## 4. Demo 1 - Idempotency

Send the folder 08 requests in this order:

1. DAY 2 - Create task with Idempotency-Key (201; captures a new UUID and task ID).
2. Retry the same task creation request (201; same task ID and original JSON).
3. Reuse key with a different body (422).

Manual request example:

```http
POST /api/tasks
Authorization: Bearer {{accessToken}}
Content-Type: application/json
Idempotency-Key: {{day2Key}}
```

```json
{"title":"Day 2 idempotent task","status":"PENDING","dueDate":"2026-12-31","userId":1}
```

Replace userId with the assigned demo user ID. The new header is optional; requests without it retain HTTP 201 and create an outbox job.

For concurrent first requests, use the delivered script from the repository root. Paste the fresh JWT when prompted.

```powershell
$userId = [long](Read-Host "Assigned demo user ID")
python scripts/idempotency_demo.py --user-id $userId
```

The script sends three sequential equivalent requests and two concurrent equivalent first requests using a second UUID. Each key produces one task ID. Reusing the first key with a changed title yields 422. It prints both UUIDs and IDs for PostgreSQL verification.

In pgAdmin or psql, use the IDs printed by the script:

```sql
SELECT user_id, idempotency_key, fingerprint, response_json->>'id' AS task_id,
       expires_at FROM idempotency_keys ORDER BY expires_at DESC;
SELECT task_id, COUNT(*) AS job_count
FROM email_jobs GROUP BY task_id ORDER BY task_id DESC;
```

Show one job per resulting task ID. A canonical serialization of validated request fields is hashed with SHA-256 (JSON field ordering does not change the fingerprint). The key is scoped to the JWT user, and its expiration is 24 hours from successful completion. Expired keys can be replaced when reused.

## 5. Demo 2 - Cursor pagination

Use failure rate 0 and delay 0 during bulk creation if you want the email queue to drain quickly. Restart using the same database and keys if changing these settings.

```powershell
$env:MOCK_FAILURE_RATE = "0"
$env:MOCK_DELAY_MS = "0"
java -jar target/task-management-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=gateway
```

In a separate terminal from the repository root:

```powershell
$userId = [long](Read-Host "Assigned demo user ID")
python scripts/pagination_demo.py --user-id $userId
```

The script creates 50 tasks, fetches the first page of 10, inserts three more tasks and traverses the remainder. It prints each page and verifies the 50 original task IDs each appear exactly once and the new records are outside that traversal. Both scripts default to NGINX on port 8080 and space requests by 300 ms. If a targeted concurrency demonstration uses the loopback backend, specify `--base-url http://127.0.0.1:8081`.

Postman requests:

| Request | Expected |
|---|---|
| GET /api/tasks?limit=10 | Up to 10 newest tasks |
| GET /api/tasks?limit=10&after={{day2Cursor}} | Next older page |
| GET /api/tasks?status=PENDING&limit=20 | Filtered status page |
| GET /api/tasks?userId={{userOneId}}&limit=20 | Filtered user page |
| GET /api/tasks?limit=999 | At most 100 results |
| GET /api/tasks?after=abc | 400 |
| GET /api/tasks?limit=0 | 400 |

The response is `{"items":[...],"nextCursor":"50"}`, or `nextCursor:null` on the last page. The service requests limit+1 rows. SQL applies ID less than cursor with descending ID order. `GET /api/tasks/{id}` and the nested `GET /api/users/{id}/tasks` retain their original response formats.

The scripts intentionally retain their demo records for inspection.

### Browser pagination demo

Copy the simple Day 2 HTML page and updated gateway configuration to your Windows NGINX installation from the repository root.

```powershell
Copy-Item .\nginx\pagination-demo.html C:\nginx\html\pagination-demo.html
Copy-Item .\nginx\nginx.conf C:\nginx\conf\nginx.conf
Set-Location C:\nginx
.\nginx.exe -t
.\nginx.exe -s reload
```

With Spring Boot running, open http://localhost:8080/pagination-demo.html. Paste a fresh JWT from Postman, click **Load first page**, then **Next page**. Each request goes through NGINX to the existing authenticated API with limit=10. The page displays the exact request and nextCursor. On the last page the next button is disabled.

## 6. Demo 3 - Async email

Stop the current backend and restart with the same DB and signing keys:

```powershell
$env:MOCK_FAILURE_RATE = "0"
$env:MOCK_DELAY_MS = "3000"
java -jar target/task-management-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=gateway
```

Run **Create task for delayed or failed email demonstration** from folder 08. Observe the 201 and its response time. The task and the job have been saved. Email simulation happens through HTTP in the background and takes three seconds once the worker starts delivery.

Look at the Spring Boot terminal for `Simulated email delivered` and `Job ... delivery succeeded, status DONE`. Run **Retrieve DONE jobs** and use the task ID to find the notification job.

## 7. Demo 4 - Failed jobs, dead-letter queue and recovery

Wait for earlier pending jobs to finish before starting, so the demonstration has a clear log. Restart with failure rate 1 and delay 3000:

```powershell
$env:MOCK_FAILURE_RATE = "1"
$env:MOCK_DELAY_MS = "3000"
java -jar target/task-management-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=gateway
```

1. Run **Create task for delayed or failed email demonstration**. It saves the task ID in day2DeadTaskId.
2. Watch logs showing the job ID, attempts and next retry timestamps.

| Failed attempt | Backoff before next eligible time |
|---|---:|
| 1 | 2 seconds |
| 2 | 4 seconds |
| 3 | 8 seconds |
| 4 | 16 seconds |
| 5 | DEAD |

Allow approximately 45?55 seconds for five attempts with the simulated delay and polling. Actual timing can vary with other jobs.

3. Run **Retrieve DEAD jobs** (GET /api/admin/jobs?status=DEAD). Expect the chosen job with attempts 5. Verify deadJobId in Postman.
4. Stop and restart Spring Boot, retaining the same DB and RSA keys:

```powershell
$env:MOCK_FAILURE_RATE = "0"
$env:MOCK_DELAY_MS = "3000"
java -jar target/task-management-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=gateway
```

5. Run **Manually retry a DEAD job** (POST /api/admin/jobs/{{deadJobId}}/retry). Expect 200, same ID, PENDING and attempts 0.
6. After delivery run **Retrieve DONE jobs** and verify the job ID is unchanged.
7. Verify a single recorded simulated email in PostgreSQL, substituting the actual job ID:

```sql
SELECT id, task_id, status, attempts, next_attempt_at FROM email_jobs WHERE id = 101;
SELECT COUNT(*) AS delivery_count FROM email_deliveries WHERE delivery_key = '101';
```

Expected count: 1.

The mock provider can also be called manually in Postman at `POST http://127.0.0.1:8081/mock/email` with No Auth, Content-Type application/json and a supplied Idempotency-Key. For an independent provider demo use a unique nonnumeric key, e.g. manual-demo-<UUID>, and a body:

```json
{"to":"user@gmail.com","subject":"New Task Assigned","body":"You have been assigned a new task."}
```

Repeating the key after success returns 200 without a new receipt or log. At failure-rate=1 a new key always fails, including after restart. At 0.3 new deliveries fail approximately 30% of the time.

## 8. Database tables and transaction boundaries

All Day 2 SQL tables are in `src/main/resources/day2-schema.sql`; the script is safe to re-run.

| Table | Columns and constraints |
|---|---|
| idempotency_keys | Composite primary key (user_id, idempotency_key UUID), SHA-256 fingerprint (64 characters), successful response_json (JSONB), expires_at |
| email_jobs | Identity id, task_id, recipient, subject, body, status, attempts, next_attempt_at, created_at, claim_token, claimed_until |
| email_deliveries | delivery_key primary key, recipient, subject, body, delivered_at |

Indexes: the task entity adds (status, id); the job queue has (status, next_attempt_at, id). Existing relationships and indexes are retained. The new tables intentionally have no foreign keys to tasks/users so their deletion behavior remains unchanged.

TaskService uses @Transactional for task creation. Its JPA insert and the JdbcTemplate outbox/key writes share the same transaction. PostgreSQL's unique composite key and INSERT ON CONFLICT prevent concurrent duplicates; a rejected or failed transaction rolls back the reservation and writes.

The worker has no transaction spanning the HTTP request. Each atomic PostgreSQL claim selects one eligible job using FOR UPDATE SKIP LOCKED, up to 10 jobs per poll. A fixed cutoff prevents retrying a failed job within the same poll. The HTTP response timeout is at least 10 seconds and at least the configured delay plus five seconds; the lease lasts another 30 seconds. A temporary PROCESSING status and lease recover abandoned jobs, and a random claim token prevents stale workers overwriting a new claim. Each HTTP request uses the same job ID as its delivery key; the provider's unique key prevents duplicate successful receipts. Attempts counts failures. DONE and DEAD jobs are excluded from automatic polling.

## 9. Day 2 file map

Java paths below are relative to `src/main/java/com/growfin/task_management_api/`.

| New file | Purpose |
|---|---|
| dto/response/TaskPageResponse.java | Cursor page response |
| exception/Day2RequestException.java | JSON-compatible 400/422 errors |
| repository/IdempotencyRepository.java | Atomic key reservation, expiry and response storage |
| enums/EmailJobStatus.java | PENDING, PROCESSING, DONE, DEAD |
| dto/request/EmailMessage.java | Shared mock provider payload |
| dto/response/EmailJobResponse.java | Email job details |
| repository/EmailJobRepository.java | Enqueue, claim, retry and update jobs |
| controller/MockEmailController.java | Local mock HTTP provider and durable delivery receipts |
| controller/EmailJobController.java | JWT-protected status listing and manual retry |
| service/EmailJobWorker.java | Scheduled HTTP delivery and backoff |
| service/EmailJobService.java | Invalid retry transition and missing job business rules |
| src/main/resources/day2-schema.sql | PostgreSQL Day 2 tables and indexes |
| nginx/pagination-demo.html | Simple browser-based cursor pagination demo |
| scripts/idempotency_demo.py | Sequential and concurrent replay demo |
| scripts/pagination_demo.py | 50-task pagination demo |
| DAY2_REVIEW.md | Review instructions and result summary |

| Modified file | Day 2 purpose |
|---|---|
| TaskManagementApiApplication.java | Enable scheduling |
| config/SecurityConfig.java | Permit local mock provider, deny mock routes otherwise |
| entity/Task.java | Composite status/ID index |
| repository/TaskRepository.java | Database keyset query |
| query/TaskQuery.java | Cursor-page query execution |
| service/TaskService.java | Transactional outbox, idempotency, bounded cursor pages |
| controller/TaskController.java | Optional UUID header and new list response |
| exception/GlobalExceptionHandler.java | Existing error DTO for Day 2 errors |
| src/main/resources/application.properties | Automatic additive SQL initialization |
| src/main/resources/application-gateway.properties | Local mock provider settings |
| postman/task_management_api.postman_collection.json | Day 2 requests and page assertions |
| README.md | Updated API descriptions and Day 2 reference |
| nginx/nginx.conf | Serve the local review page at one exact route |

## 10. Verification and scope

Compilation command: `mvn -B compile`. Executable JAR: `mvn -B "-Dmaven.test.skip=true" package`. Both completed successfully on 22 December 2026.

Manual verification used separate disposable PostgreSQL databases, loopback Spring Boot on port 18081 and a temporary copy of the existing NGINX configuration on 18080. The reviews used real RSA JWTs. The original development database and gateway were left running with their existing configuration.

| Check | Observed result |
|---|---|
| Concurrent first requests and sequential replays | Same task ID and one job per key; changed body 422; malformed UUID 400 |
| Key expiration and authenticated-user scoping | Expired key reused successfully; same UUID accepted separately for two users |
| Transactional rollback | A deliberately rejected outbox insert left no task, job or reserved key |
| Cursor pages | 50 original task IDs each seen exactly once; 3 inserted after first page were excluded |
| Limits and filters | Default 20, cap 100, invalid cursor/limit 400, combined filters preserved |
| Async response | One task creation returned 201 in 0.078 s with a 3000 ms provider delay |
| Backoff | Observed 2, 4, 8 and 16 second retry timestamps, then DEAD with attempts 5 |
| Manual recovery | Same job requeued with attempts 0, reached DONE, exactly one delivery receipt |
| Abandoned claim | Simulated expired claim recovered to DONE with no duplicate receipt |
| Provider durability | Concurrent repeated keys recorded one receipt; restart with failure rate 1 still replayed that success |
| Backpressure | Worker logged the ten-job batch limit |
| Postman and NGINX | Selected Day 1 folders, Day 2 idempotency/pagination requests and existing rate-limit request passed 86 HTTP requests and 171 assertions |
| Python review scripts | Both ran successfully through the temporary gateway |
| Production profile | Mock provider denied even with a valid JWT |

The fake provider's failure-rate=0.3 behavior uses a random per-delivery threshold and was not statistically sampled. Dead-letter requests were verified using actual HTTP calls during the failure/recovery demo. The optional cleanup folder was omitted to keep the Day 2 demonstration data available for inspection in the disposable DB; those temporary databases were removed after verification.


Automated Java tests, JaCoCo, SonarQube and CI/CD are outside the Day 2 scope. Existing automated tests were intentionally kept as they were. The Day 1 task controller and integration test assertions for GET /api/tasks expect an array and require later adaptation to items/nextCursor. TaskServiceTest also needs an EmailJobRepository mock for new task creation. These are expected incompatibilities based on source inspection; the suite has not been run for Day 2. Actual CI quality gates remain configured.

The application uses the existing JWT authentication for both admin job endpoints. There is no administrator role in Day 1, so any authenticated user can list or retry jobs during the exercise; production requires role-based authorization before exposing these routes. The fake provider and worker are enabled only with the local gateway profile, excluding prod. Outside the gateway profile outbox jobs remain PENDING; a real secure provider and authorized worker configuration are needed before production use.

No user database truncation, commit, push, merge or deployment is part of Day 2.


## 11. DAY 2 - Email Job Dashboard

Open **http://localhost:8080/** after starting the updated application with the gateway profile and reloading NGINX. The dashboard UI is served by Spring Boot from the static resources. JWT authentication and the existing NGINX rate limit apply to API requests.

### Start the upgraded application

From the repository root in your configured local PowerShell session, stop the previous Spring Boot instance before rebuilding and restarting it. Replacing a JAR while Java is running from it can cause resource-loading errors and gateway timeouts.

```powershell
mvn -B compile
mvn -B "-Dmaven.test.skip=true" package
java -jar target/task-management-api-0.0.1-SNAPSHOT.jar --spring.profiles.active=gateway
```

Keep your existing DB_URL, DB_USERNAME, DB_PASSWORD and JWT key location environment variables. The new SQL column is added automatically on startup.

If the gateway configuration has not yet been installed, in another PowerShell terminal:

```powershell
Copy-Item .\nginx\nginx.conf C:\nginx\conf\nginx.conf
Set-Location C:\nginx
.\nginx.exe -t
.\nginx.exe -s reload
```

### Demonstrate the deterministic batch

1. Sign in using an existing user's email and password.
2. Select an existing recipient and click **Generate 5 Demo Jobs**.
3. The dashboard switches to **Latest demo batch**, with live counts for those five actual jobs. Select **All jobs** to view the rest of the queue.
4. As the worker processes the batch, the first three jobs reach DONE with zero failed attempts. The last two fail and automatically retry using 2, 4, 8 and 16 second backoff.
5. After the fifth failure the final two jobs become DEAD. With a three-second provider delay and an otherwise idle queue, allow roughly one minute for the whole batch.
6. Click their individual **Retry** buttons or **Retry All Dead Jobs** for all DEAD rows in the selected view.
7. The same job IDs are requeued with attempts zero. The actual scheduled worker delivers them and all five reach DONE.

No configuration changes or application restarts are needed during these steps.

```mermaid
flowchart LR
    UI[Dashboard] -->|JWT| Login[Existing login and user API]
    UI -->|Generate| API[EmailJobController]
    API --> Tx[TaskService transactional creation]
    Tx --> T[(Five tasks)]
    Tx --> Q[(Five email jobs)]
    Q --> W[Existing scheduled worker]
    W -->|HTTP and job ID| M[Mock provider]
    M --> Q
    M --> R[(Delivery receipts)]
    W -->|DONE or backoff| Q
    UI -->|GET all jobs every 2s| Q
    UI -->|Existing retry endpoint| Q
```

The queue gains one nullable boolean column: `demo_force_failure`. NULL uses the configured normal provider failure rate. FALSE guarantees success. TRUE forces an automatic failure. The generation endpoint saves three FALSE and two TRUE rows in the same transaction as the five tasks. Provider decisions are read from persisted jobs using the worker's stable delivery key. Manual retry clears the demo failure condition and resets attempts atomically. The provider still records only successful unique keys, and the worker alone marks jobs DONE.

| API | Purpose |
|---|---|
| GET /api/admin/jobs/all | Fetch all actual job statuses with one dashboard request |
| POST /api/admin/jobs/demo?userId=1 | Create a deterministic five-job batch, return its job IDs |
| POST /api/admin/jobs/{id}/retry | Existing DEAD-to-PENDING endpoint |

All three APIs require JWT. Demo generation and the public dashboard assets are available in the local gateway profile. No role system is introduced. Normal jobs keep their original provider behavior.

New frontend files: `src/main/resources/static/index.html`, `style.css`, `app.js`.
Backend changes: `TaskService`, `EmailJobRepository`, `EmailJobService`, `EmailJobController`, `MockEmailController`, `SecurityConfig`, `day2-schema.sql`, and `nginx/nginx.conf`.


### Dashboard manual verification (23 December 2026)

The upgraded application compiled and packaged successfully. In an isolated PostgreSQL database behind NGINX, the normal failure rate was set to 1 and the provider delay to 3 seconds. The five demo jobs still produced three DONE rows with zero failed attempts and two DEAD rows with five failed attempts. Retrying the two failed jobs through the existing retry endpoint produced five DONE rows, five delivery receipts, and the same original five job IDs without restarting the application. A separate ordinary job retained the normal failure behavior.

The live local dashboard serves HTTP 200 from port 8080. The automatic schema migration retained the existing development data (2 users, 101 tasks and 98 ordinary email jobs); no demonstration tasks were created in that database during verification.
