# Task Management API

<!-- DAY 2 - Modified for Mini Project 3: cursor API, idempotency, outbox and review instructions. -->

**Mini Project 3 Day 2:** See [DAY2_REVIEW.md](DAY2_REVIEW.md) for the new PostgreSQL job queue, idempotency, cursor pagination, setup and live demonstrations.

A RESTful Task Management API built using Spring Boot and PostgreSQL. The application provides user management, task management, task assignment and filtering capabilities.

The project follows a layered monolithic architecture with SOLID-oriented refactoring, DTO mapping, centralized exception handling, validation and transaction management. It includes automated tests, mandatory JaCoCo coverage checks, modular GitHub Actions CI/CD, local SonarQube analysis and deployment to Render.

**Repository:** [task-management-api](https://github.com/Rishwanthreddypv/task-management-api)

**Mini Project 3** adds RSA JWT authentication, BCrypt credentials, task ownership authorization and an NGINX gateway to the Mini Project 2 API. The earlier project passed 137 test executions and the 100% coverage gate. Day 1 verification is documented in Section 22; Day 2 manual verification is in DAY2_REVIEW.md.

## 1. Features

### User Management

- Create a user.
- Retrieve all users.
- Retrieve a user by ID.
- Update user details.
- Delete a user.
- Retrieve all tasks assigned to a particular user.
- Gmail-only email validation.
- Case-insensitive duplicate email prevention.
- Prevent deletion of users with assigned tasks.

### Task Management

- Create a task.
- Retrieve all tasks.
- Retrieve a task by ID.
- Update task details.
- Delete a task.
- Assign and reassign tasks to users.
- Maintain task status.
- Store mandatory task due dates.
- Filter tasks by status.
- Filter tasks by user ID.
- Filter tasks by both status and user ID.

### Technical Features

- RESTful API design.
- Layered architecture.
- Constructor-based dependency injection.
- Service-to-service communication.
- Spring Data JPA and Hibernate.
- PostgreSQL integration.
- Request and response DTOs.
- Entity-DTO mapping.
- Jakarta Bean Validation.
- Custom exceptions.
- Centralized exception handling.
- SLF4J logging and exception stack traces.
- Transaction management.
- Database indexing and referential integrity.
- Java Streams and Optional.
- Postman API testing.
- JUnit, Mockito, Spring MVC, JPA and full integration tests.
- Query Object pattern and focused user lookup interface.
- JaCoCo coverage enforcement, SonarQube Quality Gate and Docker-based deployment.
- Six modular GitHub Actions workflow files.
- Stateless RS256 JWT authentication and BCrypt password hashing.
- Owner-only user and task modifications.
- NGINX reverse proxy and per-IP rate limiting.
- Public Actuator health endpoint.

## 2. Technology Stack

| Technology | Purpose |
|---|---|
| Java 27 | Programming language |
| Spring Boot 4.2.0 | Application framework |
| Spring Web | REST API development |
| Spring Security / OAuth2 Resource Server | Stateless authentication and JWT validation |
| Spring Boot Actuator | Health endpoint |
| NGINX | Reverse proxy and rate limiting |
| Spring Data JPA | Database access |
| Hibernate | Object-relational mapping |
| PostgreSQL | Relational database |
| Jakarta Validation | Request validation |
| Jackson | JSON serialization and deserialization |
| SLF4J | Application logging |
| HikariCP | Database connection pooling |
| Maven | Dependency and build management |
| Postman | API testing |
| Git and GitHub | Version control |
| JUnit / Mockito | Automated testing |
| JaCoCo 0.8.16 | Coverage measurement and enforcement |
| GitHub Actions | CI/CD orchestration |
| SonarQube Community Build | Local code quality analysis |
| Docker | Containerization |
| Render | Application and PostgreSQL hosting |

Refer to `pom.xml` for the configured Java, Spring Boot and dependency versions.

## 3. Application Architecture

The application follows a layered monolithic architecture.

```mermaid
flowchart TD
    Client[Postman / API Client] --> NGINX[NGINX port 8080]
    NGINX --> Security[Spring Security port 8081]
    Security --> Controller[Controller Layer]
    Controller --> Service[Service Layer]
    Service --> Repository[Repository Layer]
    Service --> Mapper[Mapper Layer]
    Mapper --> DTO[Request and Response DTOs]
    Mapper --> Entity[Entity Layer]
    Repository --> ORM[Spring Data JPA / Hibernate]
    ORM --> DB[(PostgreSQL)]
    Controller -. Exceptions .-> Handler[Global Exception Handler]
    Service -. Exceptions .-> Handler
    Handler --> Logger[Application Logs]
    Handler --> Client
```

### Layer Responsibilities

| Layer | Responsibility |
|---|---|
| Controller | Handles HTTP requests and responses |
| Service | Implements business logic and transaction management |
| Repository | Performs database operations |
| Entity | Represents database tables |
| DTO | Defines API request and response structures |
| Mapper | Converts entities and DTOs |
| Query | Encapsulates task filter criteria and repository query selection |
| Exception | Handles application errors centrally |

### Service Dependencies

TaskService depends on the focused `UserLookup` interface, implemented by UserService, rather than the concrete service. `TaskQuery` encapsulates selection of the repository query for optional filters.

```mermaid
flowchart TD
    UC[UserController] --> US[UserService]
    UC --> TS[TaskService]
    TC[TaskController] --> TS
    TS --> UL[UserLookup interface]
    UL --> US
    TS --> TQ[TaskQuery]
    TQ --> TR
    US --> UR[UserRepository]
    TS --> TR[TaskRepository]
    US -->|Assigned task deletion check| TR
    UR --> DB[(PostgreSQL)]
    TR --> DB
```

TaskService invokes `UserLookup.findUser()` when creating tasks, updating tasks or filtering tasks by user ID.

UserService retains access to TaskRepository to verify whether a user has assigned tasks before deletion.

This maintains a unidirectional service dependency and prevents circular dependencies between UserService and TaskService.

## 4. Project Structure

```
task-management-api/
|
|-- src/
|   |-- main/
|   |   |-- java/
|   |   |   |-- com/growfin/task_management_api/
|   |   |       |-- controller/
|   |   |       |   |-- UserController.java
|   |   |       |   |-- TaskController.java
|   |   |       |   |-- AuthController.java
|   |   |       |-- config/
|   |   |       |   |-- SecurityConfig.java
|   |   |       |   |-- JwtConfig.java
|   |   |       |-- security/
|   |   |       |   |-- JwtSubjectValidator.java
|   |   |       |   |-- SecurityErrorHandler.java
|   |   |       |
|   |   |       |-- service/
|   |   |       |   |-- UserService.java
|   |   |       |   |-- TaskService.java
|   |   |       |   |-- UserLookup.java
|   |   |       |   |-- AuthService.java
|   |   |       |   |-- JwtService.java
|   |   |       |
|   |   |       |-- query/
|   |   |       |   |-- TaskQuery.java
|   |   |       |
|   |   |       |-- repository/
|   |   |       |   |-- UserRepository.java
|   |   |       |   |-- TaskRepository.java
|   |   |       |
|   |   |       |-- entity/
|   |   |       |   |-- User.java
|   |   |       |   |-- Task.java
|   |   |       |
|   |   |       |-- dto/
|   |   |       |   |-- request/
|   |   |       |   |   |-- UserRequest.java
|   |   |       |   |   |-- TaskRequest.java
|   |   |       |   |   |-- UserCreateRequest.java
|   |   |       |   |   |-- LoginRequest.java
|   |   |       |   |
|   |   |       |   |-- response/
|   |   |       |       |-- UserResponse.java
|   |   |       |       |-- TaskResponse.java
|   |   |       |       |-- ErrorResponse.java
|   |   |       |       |-- LoginResponse.java
|   |   |       |
|   |   |       |-- mapper/
|   |   |       |   |-- UserMapper.java
|   |   |       |   |-- TaskMapper.java
|   |   |       |
|   |   |       |-- enums/
|   |   |       |   |-- TaskStatus.java
|   |   |       |
|   |   |       |-- exception/
|   |   |       |   |-- GlobalExceptionHandler.java
|   |   |       |   |-- ResourceNotFoundException.java
|   |   |       |   |-- DuplicateEmailException.java
|   |   |       |   |-- ConflictException.java
|   |   |       |   |-- InvalidTaskStatusException.java
|   |   |       |
|   |   |       |-- TaskManagementApiApplication.java
|   |   |
|   |   |-- resources/
|   |       |-- application.properties
|   |       |-- application-prod.properties
|   |       |-- application-gateway.properties
|   |
|   |-- test/                       # 15 Java test classes
|       |-- java/
|       |-- resources/application-test.properties
|
|-- database/
|   |-- email_unique_index.sql
|   |-- add_user_password_hash.sql
|-- nginx/nginx.conf
|-- scripts/
|   |-- ProvisionCredential.java
|   |-- test-rate-limit.ps1
|
|-- postman/
|   |-- task_management_api.postman_collection.json
|
|-- .github/workflows/
|   |-- ci.yml
|   |-- commit-check.yml
|   |-- pr-check.yml
|   |-- coverage.yml
|   |-- sonarqube.yml
|   |-- deploy.yml
|-- Dockerfile
|-- .dockerignore
|-- pom.xml
|-- mvnw
|-- mvnw.cmd
|-- README.md
```

## 5. Database Design

### Entity Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ TASKS : assigned_to

    USERS {
        BIGINT id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR password_hash
    }

    TASKS {
        BIGINT id PK
        VARCHAR title
        VARCHAR description
        VARCHAR status
        DATE due_date
        BIGINT user_id FK
    }
```

### Users Table

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary key, auto-generated |
| name | VARCHAR(100) | NOT NULL |
| email | VARCHAR(255) | NOT NULL, UNIQUE |
| password_hash | VARCHAR(255) | Nullable for legacy accounts |

### Tasks Table

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary key, auto-generated |
| title | VARCHAR(150) | NOT NULL |
| description | VARCHAR(1000) | Nullable |
| status | VARCHAR(20) | NOT NULL |
| due_date | DATE | NOT NULL |
| user_id | BIGINT | Foreign key, NOT NULL |

### Entity Relationship

The application maintains a many-to-one relationship between Task and User.

- A user can have multiple tasks.
- Every task must belong to exactly one user.
- The `user_id` column references `users.id`.
- A user with assigned tasks cannot be deleted.
- The relationship uses lazy fetching.
- Deleting a user does not automatically delete assigned tasks.

### Database Indexes

| Index | Table | Column / Expression |
|---|---|---|
| Primary key index | users | id |
| Primary key index | tasks | id |
| Unique email constraint index | users | email |
| idx_users_email_lower | users | LOWER(email) |
| idx_tasks_user_id | tasks | user_id |
| idx_tasks_status | tasks | status |

The expression index on `LOWER(email)` enforces case-insensitive email uniqueness at the database level when the index script is applied.

The task indexes support efficient filtering by user and status.

## 6. Task Status

The application supports the following task statuses:

| Status | Description |
|---|---|
| PENDING | Task has not been started |
| IN_PROGRESS | Task is currently being worked on |
| COMPLETED | Task has been completed |

The default status is `PENDING` when the status is omitted or null.

Task statuses are represented using a Java enum and stored as strings in PostgreSQL.

Only the supported uppercase status values are accepted.

## 7. Task Due Date

Every task must have a due date.

The due date is represented using Java's `LocalDate` and stored as a PostgreSQL `DATE` column.

| Property | Value |
|---|---|
| Java field | dueDate |
| Java type | LocalDate |
| Database column | due_date |
| Database type | DATE |
| JSON format | yyyy-MM-dd |
| Mandatory | Yes |

Example:

```json
{
    "dueDate": "2026-12-20"
}
```

The due date is required during both task creation and task update.

The request DTO uses `@NotNull` validation, and the database column has a `NOT NULL` constraint.

Both past and future dates are accepted.

The application does not implement overdue detection, deadline notifications or automatic task status changes based on due dates.

## 8. Prerequisites

Ensure the following software is installed:

- JDK compatible with the version configured in `pom.xml`.
- PostgreSQL.
- Git.
- Postman.
- Maven or the included Maven Wrapper.
- NGINX for Windows (local gateway).
- OpenSSL, available from Git for Windows or another trusted installation.

## 9. Installation and Setup

### Step 1: Clone the Repository

```bash
git clone https://github.com/Rishwanthreddypv/task-management-api.git
cd task-management-api
```

Use a separate database for automated tests; never point the test profile at the application database.

### Step 2: Create the Database

Execute the following SQL command in PostgreSQL:

```sql
CREATE DATABASE task_management_db;
CREATE DATABASE task_management_test_db;
```

### Step 3: Configure Environment Variables

Set the PostgreSQL username and password as environment variables.

Windows PowerShell:

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD=(Get-Credential -UserName $env:DB_USERNAME -Message "Local database password").GetNetworkCredential().Password
```

Linux or macOS:

```bash
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
```

Database credentials should not be hardcoded or committed to the repository.

### Step 4: Configure application.properties

The gateway profile runs Spring Boot on loopback port 8081. NGINX listens on port 8080. The production profile retains the Render PORT setting.

The gateway profile already sets `server.port=8081` and `server.address=127.0.0.1` in `application-gateway.properties`. The base datasource configuration can be overridden with environment variables.

```properties
spring.application.name=task-management-api

spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5433/task_management_db}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.open-in-view=false

logging.level.root=INFO
logging.level.com.growfin.task_management_api=INFO

server.error.include-stacktrace=never
server.error.include-message=never
server.error.include-exception=false
server.error.include-binding-errors=never
```

Update the PostgreSQL port according to your local installation. The standard PostgreSQL port is 5432.

### Step 5: Migrate Existing Databases

If the application was previously running without the due date field, add the new column before starting the updated application.

For an empty tasks table:

```sql
ALTER TABLE tasks
ADD COLUMN IF NOT EXISTS due_date DATE;

ALTER TABLE tasks
ALTER COLUMN due_date SET NOT NULL;
```

If existing tasks are present, first add the column:

```sql
ALTER TABLE tasks
ADD COLUMN IF NOT EXISTS due_date DATE;
```

Assign suitable due dates to existing records.

Example migration value:

```sql
UPDATE tasks
SET due_date = '2026-12-31'
WHERE due_date IS NULL;
```

Then enforce the mandatory constraint:

```sql
ALTER TABLE tasks
ALTER COLUMN due_date SET NOT NULL;
```

Choose appropriate due dates for existing records instead of using the example value where necessary.

For a fresh database, Hibernate can create the tables using the entity definitions.

For an existing database, apply `database/add_user_password_hash.sql` once. This adds a nullable BCrypt hash column and preserves existing records. See Section 28 for the operator credential provisioning procedure.

### Step 6: Build the Application

Configure the test database environment variables as described in Section 22 before building with tests. The example development database name is `task_management_db`; if your existing database is named `tast_management_db`, use that actual name in the development datasource URL. Do not rename or recreate an existing development database merely to match this example.

Windows:

```powershell
.\mvnw.cmd clean package
```

Linux or macOS:

```bash
./mvnw clean package
```

### Step 7: Run the Application

Windows:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=gateway"
```

Linux or macOS:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=gateway
```

After configuring the RSA keys and starting NGINX as described in Section 28, the gateway will be available at:

```
http://localhost:8080
```

### Step 8: Create the Case-Insensitive Email Index

After Hibernate creates the database tables, check for existing case-insensitive duplicate emails:

```sql
SELECT LOWER(email), COUNT(*)
FROM users
GROUP BY LOWER(email)
HAVING COUNT(*) > 1;
```

Resolve any duplicates before creating the index.

Execute the SQL script located at:

```
database/email_unique_index.sql
```

The script contains:

```sql
CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email_lower
ON users (LOWER(email));
```

This protects against duplicate email insertion at the database level, including concurrent requests.

## 10. REST API Endpoints

Base URL:

```
http://localhost:8080
```

### Authentication and health

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| POST | /api/auth/login | Issue signed JWT | 200 |
| GET | /actuator/health | Public health | 200 |

All endpoints require `Authorization: Bearer <accessToken>` except public registration, login and health. See Section 28 for account and task ownership rules.

### User Management APIs

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| POST | /api/users | Create user | 201 |
| GET | /api/users | Get all users | 200 |
| GET | /api/users/{id} | Get user by ID | 200 |
| PUT | /api/users/{id} | Update user | 200 |
| DELETE | /api/users/{id} | Delete user | 204 |
| GET | /api/users/{id}/tasks | Get tasks assigned to user | 200 |

### Task Management APIs

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| POST | /api/tasks | Create task | 201 |
| GET | /api/tasks | Get a cursor-based page of tasks | 200 |
| GET | /api/tasks/{id} | Get task by ID | 200 |
| PUT | /api/tasks/{id} | Update task | 200 |
| DELETE | /api/tasks/{id} | Delete task | 204 |

### Task Filtering

The GET tasks endpoint supports optional query parameters. DAY 2 adds a default limit of 20, a maximum of 100 and an optional `after` cursor. It returns an object containing `items` and `nextCursor` in descending ID order.

| Endpoint | Description |
|---|---|
| /api/tasks?status=PENDING | Filter by status |
| /api/tasks?status=IN_PROGRESS | Filter by status |
| /api/tasks?status=COMPLETED | Filter completed tasks |
| /api/tasks?userId=1 | Filter by user |
| /api/tasks?status=PENDING&userId=1 | Filter by status and user |
| /api/tasks?limit=10&after=50 | Day 2 keyset pagination |

All existing endpoint paths remain available, including login and health. Day 2 adds authenticated job listing and retry endpoints and the local-only mock email provider. Filtering continues to use query parameters on the task endpoint.

## 11. Sample API Requests and Responses

All POST and PUT requests use the following header:

```
Content-Type: application/json
```

### Create User

```
POST /api/users
```

Request:

```json
{
    "name": "Rishwanth",
    "email": "rishwanth@gmail.com",
    "password": "<your-password>"
}
```

Response — 201 Created:

```json
{
    "id": 1,
    "name": "Rishwanth",
    "email": "rishwanth@gmail.com"
}
```

The response includes a Location header:

```
Location: /api/users/1
```

### Login

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
    "username": "rishwanth@gmail.com",
    "password": "<your-password>"
}
```

Successful response:

```json
{
    "accessToken": "<signed-jwt>",
    "tokenType": "Bearer",
    "expiresIn": 900
}
```

Supply the returned token as the Authorization header on protected requests.

### Update User

```
PUT /api/users/1
```

Request:

```json
{
    "name": "Rishwanth",
    "email": "rishwanth.updated@gmail.com"
}
```

Response — 200 OK:

```json
{
    "id": 1,
    "name": "Rishwanth",
    "email": "rishwanth.updated@gmail.com"
}
```

### Create Task

```
POST /api/tasks
```

Request:

```json
{
    "title": "Learn Spring Boot",
    "description": "Implement REST API operations",
    "status": "PENDING",
    "dueDate": "2026-12-20",
    "userId": 1
}
```

Response — 201 Created:

```json
{
    "id": 1,
    "title": "Learn Spring Boot",
    "description": "Implement REST API operations",
    "status": "PENDING",
    "dueDate": "2026-12-20",
    "userId": 1
}
```

### Get Task by ID

```
GET /api/tasks/1
```

Response — 200 OK:

```json
{
    "id": 1,
    "title": "Learn Spring Boot",
    "description": "Implement REST API operations",
    "status": "PENDING",
    "dueDate": "2026-12-20",
    "userId": 1
}
```

### Update Task

```
PUT /api/tasks/1
```

Request:

```json
{
    "title": "Learn Spring Boot",
    "description": "Complete REST API implementation",
    "status": "IN_PROGRESS",
    "dueDate": "2026-12-25",
    "userId": 1
}
```

Response — 200 OK:

```json
{
    "id": 1,
    "title": "Learn Spring Boot",
    "description": "Complete REST API implementation",
    "status": "IN_PROGRESS",
    "dueDate": "2026-12-25",
    "userId": 1
}
```

### Filter Tasks

```
GET /api/tasks?status=IN_PROGRESS&userId=1
```

Response — 200 OK:

```json
{
    "items": [
        {
            "id": 1,
            "title": "Learn Spring Boot",
            "description": "Complete REST API implementation",
            "status": "IN_PROGRESS",
            "dueDate": "2026-12-25",
            "userId": 1
        }
    ],
    "nextCursor": null
}
```

### Delete Task

```
DELETE /api/tasks/1
```

Response — 204 No Content.

### Delete User

```
DELETE /api/users/1
```

Response — 204 No Content, provided the user has no assigned tasks.

The IDs in these examples are illustrative. Actual IDs are generated by PostgreSQL.

## 12. Input Validation

### User Validation

| Field | Validation |
|---|---|
| name | Required, non-blank, maximum 100 characters |
| email | Required, valid email format, Gmail domain only, maximum 255 characters |
| id | Positive number |

Email addresses are normalized to lowercase before storage. Registration requires a non-blank password with at least 8 characters and no more than 72 UTF-8 bytes. Passwords are hashed with BCrypt and omitted from API responses.

### Task Validation

| Field | Validation |
|---|---|
| title | Required, non-blank, maximum 150 characters |
| description | Optional, maximum 1000 characters |
| status | Valid TaskStatus enum value |
| dueDate | Mandatory, valid date |
| userId | Required, positive, must reference an existing user |
| id | Positive number |

Validation is performed using Jakarta Bean Validation annotations such as:

- `@NotBlank`
- `@NotNull`
- `@Email`
- `@Pattern`
- `@Size`
- `@Positive`

Request DTO validation is triggered using `@Valid` in the controller layer.

## 13. Exception Handling

The application uses a centralized `GlobalExceptionHandler` implemented using `@RestControllerAdvice`.

Exceptions are converted into consistent HTTP error responses.

### Custom Exceptions

| Exception | Purpose | HTTP Status |
|---|---|---|
| ResourceNotFoundException | User or task does not exist | 404 |
| DuplicateEmailException | Email already exists | 409 |
| ConflictException | Business operation conflict | 409 |
| InvalidTaskStatusException | Unsupported task status | 400 |

### HTTP Status Codes

| Status | Description |
|---|---|
| 200 OK | Successful retrieval or update |
| 201 Created | Resource created successfully |
| 204 No Content | Resource deleted successfully |
| 400 Bad Request | Invalid request or validation failure |
| 401 Unauthorized | Missing or invalid JWT, or invalid credentials |
| 403 Forbidden | Authenticated user lacks modification permission |
| 429 Too Many Requests | NGINX per-IP rate exceeded |
| 404 Not Found | Resource does not exist |
| 405 Method Not Allowed | Unsupported HTTP method |
| 409 Conflict | Duplicate email or business conflict |
| 415 Unsupported Media Type | Unsupported request content type |
| 422 Unprocessable Entity | Day 2 idempotency key reused with a different task request |
| 500 Internal Server Error | Unexpected application failure |

### Missing Due Date Error

Request:

```json
{
    "title": "Learn Spring Boot",
    "status": "PENDING",
    "userId": 1
}
```

Response — 400 Bad Request:

```json
{
    "timestamp": "2026-12-09T14:30:00",
    "status": 400,
    "error": "Bad Request",
    "message": "Validation failed",
    "path": "/api/tasks",
    "fieldErrors": {
        "dueDate": "Due date is required"
    }
}
```

### Resource Not Found Error

```json
{
    "timestamp": "2026-12-09T14:30:00",
    "status": 404,
    "error": "Not Found",
    "message": "User not found with id: 999",
    "path": "/api/users/999"
}
```

### Duplicate Email Error

```json
{
    "timestamp": "2026-12-09T14:30:00",
    "status": 409,
    "error": "Conflict",
    "message": "Email already exists",
    "path": "/api/users"
}
```

Error messages and timestamps may vary depending on the request and configured exception messages.

## 14. Logging

The application uses SLF4J for centralized logging.

Exception stack traces are printed in backend logs to assist debugging.

- WARN is used for expected client errors and validation failures.
- ERROR is used for unexpected application and server failures.

Example:

```java
log.warn("Resource not found: " + request.getRequestURI(), ex);
```

```java
log.error("Unexpected error: " + request.getRequestURI(), ex);
```

Stack traces are not included in API responses. Clients receive structured error messages without internal implementation details.

Validation, malformed request and conflict warnings record the request path without exception details so rejected passwords and other request values stay out of logs. Authentication and authorization failures return safe JSON messages. Server exceptions retain stack traces for diagnostics.

## 15. Transaction Management

The service layer uses Spring's `@Transactional` annotation.

Write operations use:

```java
@Transactional
```

Read operations use:

```java
@Transactional(readOnly = true)
```

Transaction management ensures that database operations participate in a consistent transactional context.

By default, unchecked exceptions cause transactional operations to roll back.

TaskService calls UserService within the existing transaction using Spring's default REQUIRED propagation behaviour.

## 16. Business Rules

- Every user must have a unique email address.
- Only Gmail addresses are accepted.
- Email uniqueness is case-insensitive.
- Every task must be assigned to an existing user.
- Every task must have a title.
- Every task must have a due date.
- Task descriptions are optional.
- Tasks use PENDING as the default status.
- Tasks can be reassigned to another existing user.
- Users with assigned tasks cannot be deleted.
- Nonexistent resources return 404 Not Found.
- Invalid requests return 400 Bad Request.
- Filtering without matching tasks returns an empty list for valid filters.
- Filtering by a nonexistent user returns 404 Not Found.
- PUT requests update all editable resource fields.

## 17. Testing Using Postman

Import `postman/task_management_api.postman_collection.json`. It retains the original CRUD, filtering, validation, conflict and cleanup scenarios and adds authentication and ownership checks.

1. Start PostgreSQL, Spring Boot (gateway profile) and NGINX.
2. Open the collection Variables tab. Set `baseUrl` to `http://localhost:8080`.
3. Set `emailOne` and `emailTwo` to unique disposable Gmail addresses. Enter distinct local-only values for `passwordOne` and `passwordTwo` (8 to 72 UTF-8 bytes). Keep credentials and tokens out of shared/exported collections.
4. Run folders 01 through 05 in the Collection Runner with a delay of 350 ms between requests. Registration and login capture IDs and JWTs. Task creation captures task IDs. Select Keep variable values if you plan to run optional folders later.
5. Examine the response assertions, including owner updates, non-owner update/delete failures (403), missing/invalid token failures (401), public health (200), and unchanged task data after denied operations.
6. Include optional folder 06 in the same run to launch concurrent requests and check that NGINX returns JSON 429. You can also run the PowerShell script in Section 28.
7. Include optional folder 07 to delete the created tasks and users with the correct owners' tokens. It waits for the rate-limit allowance to recover from the burst. Retain records by skipping cleanup. For Day 2, skip folder 07 and use folder 08 after folders 01 through 05 with variables retained. Run the dead-letter requests individually after the appropriate provider configuration.

Day 1 local verification with Newman 6.2.3 through NGINX 1.31.11 passed all 54 saved requests, 30 additional concurrent requests and 149 assertions, including optional cleanup. The backend listener was confirmed as 127.0.0.1:8081 and zero demo rows remained after cleanup.

If a token expires, rerun the respective login request. Resource IDs are captured dynamically, so database truncation is unnecessary. Use unique emails for subsequent runs or clean up the prior demo records.

Verify records using safe projections that omit credential hashes.

```sql
SELECT id, name, email FROM users ORDER BY id;
SELECT * FROM tasks ORDER BY id;
```

## 18. Design Decisions

| Decision | Reason |
|---|---|
| Layered architecture | Separation of responsibilities |
| Constructor injection | Explicit dependencies and easier testing |
| DTOs | Prevent direct exposure of persistence entities |
| Mapper classes | Centralize object conversion |
| Service-to-service communication | Centralize user retrieval logic |
| Unidirectional service dependency | Avoid circular bean dependencies |
| Many-to-one relationship | Multiple tasks can belong to one user |
| Lazy fetching | Avoid unnecessary user retrieval |
| Enum string storage | Readable and stable task status values |
| LocalDate for due date | Represents a date without unnecessary time information |
| DTO and database validation | Protect API correctness and data integrity |
| Database indexes | Improve common lookup and filtering operations |
| Global exception handling | Consistent error responses |
| SLF4J logging | Configurable application logging and debugging |
| Environment variables | Avoid hardcoded database credentials |
| Service-layer transactions | Maintain transactional consistency |
| Java Streams | Simplify entity-to-DTO list transformations |
| Optional | Handle missing database records explicitly |

## 19. Version Control

The project follows a feature-branch development workflow.

Changes are developed in separate Git branches and submitted through pull requests.

Typical branch categories:

- `feature/` — New functionality.
- `refactor/` — Architectural and code improvements.
- `docs/` — Documentation changes.
- `fix/` — Bug fixes.

Example:

```bash
git checkout -b feature/task-due-date
git add .
git commit -m "feat: add mandatory due date to tasks"
git push -u origin feature/task-due-date
```

Pull requests must satisfy the configured required automated checks before merging into the main branch. Human approval is not mandatory in this solo-project configuration.

## 20. Current Scope and Future Enhancements

The current implementation includes the REST API, relational database design, validation, SOLID refactoring, automated testing, modular CI/CD and Mini Project 3 security. The existing Render deployment awaits separately approved configuration and deployment.

Potential future enhancements include:

- Email ownership verification and password recovery.
- Additional sorting options.
- Swagger/OpenAPI documentation.
- Automated database migrations.
- React frontend integration.

These enhancements are outside the scope of the current implementation.

## 21. Project Summary

The Task Management API demonstrates the implementation of a structured backend application using Spring Boot and PostgreSQL.

It includes RESTful CRUD operations, relational entity mapping, mandatory task due dates, task filtering, service-to-service communication, transaction management, DTO mapping, input validation and centralized exception handling.

The application is designed to be simple, maintainable, extensible and suitable for learning enterprise backend development practices. The implementation includes JWT authentication, task ownership checks, NGINX rate limiting, enforced 100% JaCoCo coverage, modular CI/CD and local SonarQube.


## 22. Automated Testing and Coverage

The Day 1 Mini Project 3 suite contains 15 test classes and 148 executions, including all 137 earlier executions with their original business assertions. The newly added tests cover signed JWTs, password hashing, account ownership, task ownership and JSON security errors.

| Test category | Test classes |
|---|---|
| Service | TaskServiceTest, UserServiceTest |
| Controller | TaskControllerTest, UserControllerTest |
| Repository | TaskRepositoryTest, UserRepositoryTest |
| Mapper | TaskMapperTest, UserMapperTest |
| DTO and enum | TaskResponseTest, TaskStatusTest |
| Exception handling | GlobalExceptionHandlerTest |
| Query object | TaskQueryTest |
| Application context | TaskManagementApiApplicationTests |
| End-to-end integration | TaskManagementIntegrationTest |
| Security errors | SecurityErrorHandlerTest |

JUnit and Mockito cover business logic and repository delegation; Spring test slices and full integration tests cover HTTP and persistence behavior. The PostgreSQL test database is separate from development and Render databases.

### Local test setup (Windows PowerShell)

Ensure PostgreSQL is running on port 5433 and `task_management_test_db` exists. Create it once if necessary. Remove inherited production datasource overrides before running tests.

```powershell
Remove-Item Env:SPRING_DATASOURCE_URL -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_DATASOURCE_USERNAME -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_DATASOURCE_PASSWORD -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
$env:TEST_DB_USERNAME = "postgres"
$env:TEST_DB_PASSWORD = (Get-Credential -UserName $env:TEST_DB_USERNAME -Message "Test database password").GetNetworkCredential().Password
$env:TEST_DB_PORT = "5433"
.\mvnw.cmd clean verify
```

Use your actual local username and password. These PowerShell variables are session-specific. On Linux/macOS, export the equivalent variables and execute `bash mvnw -B clean verify`.

The test profile uses `spring.jpa.hibernate.ddl-auto=create-drop`. **Never configure it to use a development or deployed database.**

### Coverage requirements

| Metric | Minimum enforced by POM | Final reported result |
|---|---:|---:|
| Line coverage | 100% | 100% |
| Branch coverage | 100% | 100% |
| Instruction coverage | 100% | 100% |

JaCoCo runs during Maven verification; the build fails if any configured coverage threshold is unmet. Reports:

- `target/surefire-reports/` — test execution reports
- `target/site/jacoco/index.html` — HTML coverage report
- `target/site/jacoco/jacoco.xml` — coverage input for SonarQube

Day 1 local verification on 20 December 2026 passed all 148 tests with zero failures, errors or skipped tests. JaCoCo reported 475 covered lines, 80 covered branches and 1,682 covered instructions with zero misses. Test count and coverage are recorded in the generated Maven reports. Full-context tests generate ephemeral RSA key pairs at runtime and override the key resource locations. The PostgreSQL test configuration and CI service are retained; GitHub Actions requires no signing secrets for tests.

**DAY 2 scope:** Automated Java tests, JaCoCo, SonarQube and CI/CD are deferred. The existing task list tests expect the old array shape and some service tests require an outbox dependency mock. See DAY2_REVIEW.md for the current manual verification and compatibility notes.

The accompanying Excel test catalog maps test IDs 001–116 to their source files, method names and descriptions.

## 23. SOLID Principles and Design Patterns

| Principle | Application |
|---|---|
| SRP | TaskQuery handles filter selection; services orchestrate business logic; mappers handle conversion. |
| OCP | Filtering changes are localized in TaskQuery. Adding new criteria still requires extending or modifying its logic; no claim of complete OCP compliance is made. |
| LSP | UserLookup implementations should preserve the existing user retrieval and missing-user exception contract. No artificial inheritance hierarchy is introduced. |
| ISP | TaskService consumes only UserLookup.findUser rather than all user-management methods. |
| DIP | TaskService depends on the UserLookup abstraction; Spring injects UserService. |

### Design patterns

| Pattern / technique | Implementation |
|---|---|
| Repository | Spring Data JPA UserRepository and TaskRepository |
| Query Object | TaskQuery stores status and user ID criteria and selects one of four existing repository queries |
| Mapper | UserMapper and TaskMapper; TaskMapper.toEntity reuses updateEntity |
| MVC | Spring MVC REST request handling |
| Dependency injection | Constructor injection of collaborators |
| Proxy | Spring transaction interception |
| Singleton scope | Default Spring-managed bean scope; not a manually implemented GoF singleton |

The Mini Project 2 refactor required no new dependencies or schema changes. Mini Project 3 adds the approved credential column, user registration password and security dependencies.

## 24. Modular CI/CD Pipeline

GitHub Actions replaces a separate Jenkins installation in this implementation. Five reusable workflows are coordinated by `ci.yml`.

| Workflow | Responsibility |
|---|---|
| ci.yml | Triggers, job dependencies and main-branch conditions |
| commit-check.yml | Conventional commit message validation |
| pr-check.yml | Conventional PR title and nonempty description validation |
| coverage.yml | Java 27, PostgreSQL 18 service, Maven verify, reports and build artifacts |
| sonarqube.yml | Self-hosted Windows runner, local SonarQube scanner and Quality Gate |
| deploy.yml | Render deployment and exact commit verification |

```mermaid
flowchart TD
    A[Push to main / PR / manual run] --> B[Commit validation]
    A --> C[PR validation on PR events]
    B --> D[Build, tests and JaCoCo]
    C --> D
    D --> E{Successful build on main, not PR?}
    E -->|No| F[Finish without deployment]
    E -->|Yes| G[Local SonarQube Quality Gate]
    G -->|Pass| H[Render deploy exact commit SHA]
    G -->|Fail| I[Deployment blocked]
    H --> J[Poll status and verify deployed SHA]
```

The coverage workflow creates its own disposable PostgreSQL service and uploads `test-reports` and `build-output` artifacts. SonarQube downloads the build output in the same workflow run and imports the JaCoCo XML report. Deployment is allowed only after the build and Quality Gate succeed on `main`; the deployment script checks that the live commit equals `GITHUB_SHA`.

### Required PR checks

Configure main-branch protection with the actual reported reusable workflow check names:

- `Commit Check / Validate Commit`
- `PR Check / Validate PR`
- `Build, Test and Coverage / Verify Coverage`

Require the branch to be up to date before merging. Preserve protection against force pushes and deletion. SonarQube and deployment run after merge, so they are not required PR checks.

### GitHub Actions settings

| Type | Name | Purpose |
|---|---|---|
| Secret | SONAR_TOKEN | Local scanner authentication |
| Secret | RENDER_API_KEY | Render API authentication |
| Variable | SONAR_HOST_URL | Local server URL, normally http://localhost:9000 |
| Variable | SONAR_PROJECT_KEY | SonarQube project key |
| Variable | RENDER_SERVICE_ID | Render web service identifier |

Never commit tokens, real database passwords or private credentials.

## 25. Local SonarQube and Runner Startup

The deployment-gating SonarQube analysis runs on the local Windows self-hosted runner, not on SonarQube Cloud. A separate Cloud automatic analysis, if enabled, is independent and does not control deployment.

After a laptop restart:

1. Open Docker Desktop and wait until its engine is ready.
2. List existing containers and start the existing SonarQube container.
3. Verify the dashboard at http://localhost:9000.
4. Start the registered GitHub Actions runner in a separate PowerShell terminal.

```powershell
docker ps -a
# Replace sonarqube if your existing container has another name.
docker start sonarqube
cd C:\Users\rishw\actions-runner
.\run.cmd
```

Keep the runner terminal open unless the runner is already installed and running as a Windows service. Do not create a new SonarQube container or register a new runner after each restart.

The runner should report `Listening for Jobs`. Check its online status in repository Settings > Actions > Runners.

The laptop must be online for the local SonarQube job to finish. The existing deployed application continues to operate independently of the laptop. Local PostgreSQL is needed only for local application development and testing, not for the GitHub-hosted coverage job.

## 26. Docker and Render Deployment

The Dockerfile uses a multi-stage Java 27 build and runtime image. Maven builds the executable JAR; the runtime starts it with `java -jar`. The CI pipeline verifies tests before requesting deployment.

The Render web service uses the Dockerfile and a separate Render PostgreSQL database in the same region. The production profile uses environment-provided credentials and a configurable HTTP port.

| Render environment variable | Value |
|---|---|
| SPRING_PROFILES_ACTIVE | prod |
| SPRING_DATASOURCE_URL | JDBC URL for the Render PostgreSQL database |
| SPRING_DATASOURCE_USERNAME | Render database username |
| SPRING_DATASOURCE_PASSWORD | Render database password |
| JWT_PUBLIC_KEY_LOCATION | `file:/etc/secrets/jwt-public.pem` |
| JWT_PRIVATE_KEY_LOCATION | `file:/etc/secrets/jwt-private.pem` |

Use the actual Render connection details; do not paste an external connection URL into the password field. Disable Render automatic deploys when using this pipeline, so deployment is controlled by the verified GitHub Actions commit.

For a fresh database, apply `database/email_unique_index.sql` after tables exist and verify the expression index. This manual setup is required for database-level case-insensitive uniqueness; Hibernate's ordinary unique constraint alone is insufficient.

### Deployment verification

- Confirm the CI build and local SonarQube Quality Gate passed.
- Confirm Render deployment status is live and the deployed commit matches the verified commit.
- Use the public service URL shown in the Render dashboard as the API base URL.
- Check public health and login, then `GET /api/users` and `GET /api/tasks` with a valid access token and disposable demo data.

The exact public Render service URL is not included here because it was not supplied in the README or confirmed in this documentation session.

## 27. Final Project Status

As of 11 December 2026, the developer confirmed successful local coverage verification, PR validation, SOLID refactoring deployment and deployment through the modular CI/CD pipeline. The local SonarQube Quality Gate is the deployment gate. The latest reports and deployed commit can be inspected in GitHub Actions, local SonarQube and Render.

Mini Project 3 introduces authentication, ownership authorization and rate limiting. Production gateway configuration awaits approval. Automated schema migrations, additional sorting, email ownership verification, password recovery and operational monitoring remain possible enhancements.

---

**Project:** Task Management API

**Organization:** Growfin

**Purpose:** Backend Development Intern Training - Mini Project 3


## 28. Mini Project 3 local gateway and security setup

### Generate and configure RSA keys (Windows PowerShell)

From the repository root, generate a 2048-bit RSA key pair once. Git for Windows includes OpenSSL at the example path below. If OpenSSL is already on PATH, use `openssl` directly.

```powershell
$openssl = "C:\Program Files\Git\usr\bin\openssl.exe"
New-Item -ItemType Directory -Force keys | Out-Null
if (Test-Path keys/jwt-private.pem) { throw 'Signing key already exists' }
& $openssl genpkey -quiet -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/jwt-private.pem
& $openssl pkey -in keys/jwt-private.pem -pubout -out keys/jwt-public.pem
$env:JWT_PRIVATE_KEY_LOCATION = "file:" + (Resolve-Path keys/jwt-private.pem).Path.Replace('\', '/')
$env:JWT_PUBLIC_KEY_LOCATION = "file:" + (Resolve-Path keys/jwt-public.pem).Path.Replace('\', '/')
```

Keep the private PEM readable only by the application operator and account. Do not overwrite an existing signing pair unless intentionally rotating keys, since existing JWTs will become invalid. The `keys/` directory and PEM files are excluded from Git and Docker. The application requires externally provided PKCS#8 private and X.509 public PEM files.

### Provision credentials for existing users

Create new users with `POST /api/users` and the additional required `password` field. The response still contains only ID, name and email. For existing users, apply `database/add_user_password_hash.sql` once before provisioning. Hibernate's existing update mode is also compatible with the nullable column.

After verifying the identity of an existing user, a database operator can initialize their password from a private interactive terminal. Select the correct database and user ID first.

```powershell
$env:PROVISION_DB_URL = "jdbc:postgresql://localhost:5433/task_management_db"
$env:PROVISION_DB_USERNAME = "postgres"
$env:PROVISION_DB_PASSWORD = (Get-Credential -UserName $env:PROVISION_DB_USERNAME).GetNetworkCredential().Password
mvn dependency:build-classpath "-Dmdep.outputFile=target/provision-classpath.txt" "-DincludeScope=runtime"
java --class-path (Get-Content -Raw target/provision-classpath.txt).Trim() scripts/ProvisionCredential.java
Remove-Item Env:PROVISION_DB_PASSWORD
```

The utility reads the password without echoing it, hashes it with BCrypt and updates only the specified existing user whose password hash is NULL. Local verification migrated a disposable legacy database, provisioned a user, and confirmed that the original user and related task were preserved. It never overwrites an existing credential. Existing users cannot log in until their initial credential is provisioned. There is no public password-provisioning endpoint.

### Start Spring Boot

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5433/task_management_db"
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USERNAME).GetNetworkCredential().Password
mvn spring-boot:run "-Dspring-boot.run.profiles=gateway"
```

The gateway profile binds Spring Boot to 127.0.0.1:8081. The default Render production profile retains its configurable PORT and network binding.

### Install and start NGINX on Windows

1. Download the Windows mainline or stable ZIP from [nginx.org](https://nginx.org/en/download.html).
2. Extract it, for example to `C:\nginx`.
3. From the repository root, copy the project's `nginx/nginx.conf` into the extracted NGINX installation and start NGINX.

```powershell
Copy-Item .\nginx\nginx.conf "C:\nginx\conf\nginx.conf"
Set-Location C:\nginx
.\nginx.exe -t
Start-Process .\nginx.exe -WindowStyle Hidden
curl.exe -i http://localhost:8080/actuator/health
curl.exe -i http://localhost:8080/api/tasks
```

Expected results are HTTP 200 with health status UP and HTTP 401 with JSON for the protected task endpoint. After modifying the configuration, run `.\nginx.exe -t` and `.\nginx.exe -s reload`. Stop gracefully with `.\nginx.exe -s quit` or immediately with `.\nginx.exe -s stop`.

### Endpoint access policy

| Endpoint | Access |
|---|---|
| POST /api/users | Public registration with password |
| POST /api/auth/login | Public login |
| GET /actuator/health | Public |
| GET /api/users, GET /api/users/{id} | Authenticated |
| PUT /api/users/{id}, DELETE /api/users/{id} | Account owner |
| GET /api/users/{id}/tasks | Authenticated |
| GET /api/tasks, GET /api/tasks/{id} | Authenticated |
| POST /api/tasks | Authenticated, may assign to another user |
| PUT /api/tasks/{id}, DELETE /api/tasks/{id} | Current task owner |

The task owner can reassign a task. After reassignment only the new owner can modify or delete it. Task filtering remains available to authenticated users. Account email changes retain the same JWT subject since it identifies the database ID. The JWT subject is validated against the user repository, so tokens for deleted users are rejected.

### JWT authentication flow

```mermaid
sequenceDiagram
    participant Client
    participant NGINX
    participant Spring as Spring Boot
    participant DB as PostgreSQL
    Client->>NGINX: POST /api/auth/login
    NGINX->>Spring: Forward request
    Spring->>DB: Look up normalized email
    DB-->>Spring: User and BCrypt hash
    Spring->>Spring: BCrypt match and sign RS256 token
    Spring-->>NGINX: accessToken, Bearer, 900
    NGINX-->>Client: 200 JSON
    Client->>NGINX: GET /api/tasks + Bearer token
    NGINX->>Spring: Forward request and Authorization header
    Spring->>Spring: Verify RS256, issuer, expiry, subject
    Spring->>DB: Read data
    Spring-->>Client: 200 JSON through NGINX
```

JWT claims contain user ID as the string subject, issuer `task-management-api`, issued-at and expiry. The expiry is 15 minutes with zero clock-skew allowance. JWT verification remains local to the application using the RSA public key. The security chain disables CSRF for this stateless bearer API and disables form login, HTTP Basic authentication and the default logout endpoint. All credential failures receive the same 401 JSON message. Ownership checks happen inside service transactions before modifying data. Task writes use a row lock to prevent concurrent ownership changes between verification and writing.

### Key classes for a technical review

| Component | Responsibility |
|---|---|
| `SecurityConfig.securityFilterChain` | Defines public routes and requires JWT authentication everywhere else. Configures stateless sessions. |
| `JwtConfig` | Loads external RSA keys, fixes the trusted algorithm to RS256 and wires issuer, time and subject validators. |
| `AuthService.login` | Looks up the email and verifies the BCrypt hash; uses a dummy hash for missing credentials. |
| `JwtService.issue` | Encodes the user ID, issuer, issuance time and expiry into a signed JWT. |
| `JwtSubjectValidator.validate` | Checks that the subject is a positive, canonical ID for an existing database user. |
| `SecurityErrorHandler` | Writes the existing error response DTO for security-filter 401 and 403 errors. |
| `TaskService.findOwnedTaskForUpdate` | Finds and locks the task, then compares the stored owner ID to the authenticated user ID. |
| `@Transactional` and `@Lock(PESSIMISTIC_WRITE)` | Keep the ownership check and database write within one transaction. |

### NGINX request flow and rate limit

```mermaid
flowchart TD
    Client[Client IP] --> Gateway[NGINX 8080]
    Gateway --> Limit{API rate allowance}
    Limit -->|Allowed| App[Spring Boot 127.0.0.1:8081]
    Limit -->|Exceeded| Error[429 JSON]
    App --> Auth{JWT and ownership}
    Auth -->|Invalid| Unauthorized[401 or 403 JSON]
    Auth -->|Permitted| DB[(PostgreSQL)]
```

Each connection IP has an allowance of five requests per second, with a burst of five and immediate processing. The limit covers all /api/ requests including registration and login. /actuator/health is proxied independently. Requests rejected by the gateway never reach Spring Boot.

After signing in through Postman, copy a valid access token for the local test. From the repository root:

```powershell
$token = Read-Host "Paste a disposable local access token"
.\scripts\test-rate-limit.ps1 -AccessToken $token
```

The script sends 30 concurrent requests and asserts both HTTP 200 and HTTP 429, including the JSON error content type and body. During local verification with NGINX 1.31.11, 6 GET requests succeeded and 24 were rejected. A separate 30-request POST burst returned 6 creations and 24 rejections, with exactly 6 rows persisted in the disposable PostgreSQL database. Sequential requests with a delay of at least 300 ms normally stay within the rate.

### Automated verification and CI/CD

Follow the PostgreSQL test setup in Section 22 and run `mvn clean verify`. All original test cases remain, with focused controller tests using mock JWT principals and full integration tests using actual RSA-signed JWTs. Test keys are generated only in the test process and removed when it exits. Production keys are never needed in GitHub Actions. The existing mandatory JaCoCo limits, workflow triggers, SonarQube and deployment checks are unchanged.

### Production deployment preparation (requires separate approval)

The existing Render service will require matching RSA PEM secret files, the two JWT key location environment variables listed in Section 26, and database migration/provisioning before deploying the upgraded application. Use a dedicated production RSA pair. The test setup does not use production keys.

Recommended architecture is a public HTTPS NGINX web service forwarding over Render's private network to a private Spring Boot service and its existing PostgreSQL database. This keeps gateway rate limits effective by preventing direct public backend access. The public gateway needs a Render-specific upstream hostname, the platform's PORT setting, and an approved deployment plan. Hosting and URL changes may be involved.

For actual client-IP rate limiting behind Render's edge proxy, confirm its documented trusted proxy addresses and how it sets the forwarding header. Configure `set_real_ip_from` only for those verified addresses, `real_ip_header` with the verified header, and `real_ip_recursive on` where appropriate. Outside that trust boundary, use the socket IP and discard client-supplied forwarding headers. Use HTTPS in production.

No live service, workflow trigger, Dockerfile or deployment was modified for this local upgrade.


## 29. DAY 2 - Mini Project 3 System Design

The Day 2 upgrade adds:

- Optional per-authenticated-user UUID idempotency keys for task creation, with SHA-256 fingerprints and successful response replay for 24 hours.
- Descending cursor pages for `GET /api/tasks` with the existing status and user filters.
- Task and email job creation within a single transaction.
- A local Spring scheduled worker claiming up to ten eligible jobs per poll and calling a simulated HTTP email provider.
- Persisted delivery receipts, exponential retries, dead-letter listing and manual retry.

The local `gateway` profile exposes the provider at `http://127.0.0.1:8081/mock/email` only on loopback. Set `MOCK_FAILURE_RATE` (default 0.3) and `MOCK_DELAY_MS` (default 3000) before starting or restarting the application. NGINX configuration is unchanged.

See [DAY2_REVIEW.md](DAY2_REVIEW.md) for exact startup commands, both Python demonstration scripts, Postman steps, schema details and verification results.
