# Task Management API

A RESTful Task Management API built using Spring Boot and PostgreSQL. The application provides user management, task management, task assignment and filtering capabilities.

The project follows a layered architecture with separation of concerns, dependency injection, DTO-based communication, centralized exception handling, input validation and transaction management.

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

## 2. Technology Stack

| Technology | Purpose |
|---|---|
| Java | Programming language |
| Spring Boot | Application framework |
| Spring Web | REST API development |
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

Refer to `pom.xml` for the configured Java, Spring Boot and dependency versions.

## 3. Application Architecture

The application follows a layered monolithic architecture.

```mermaid
flowchart TD
    Client[Postman / API Client] --> Controller[Controller Layer]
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
| Exception | Handles application errors centrally |

### Service Dependencies

TaskService delegates user retrieval and validation to UserService instead of directly accessing UserRepository.

```mermaid
flowchart TD
    UC[UserController] --> US[UserService]
    UC --> TS[TaskService]
    TC[TaskController] --> TS
    TS --> US
    US --> UR[UserRepository]
    TS --> TR[TaskRepository]
    US -->|Assigned task deletion check| TR
    UR --> DB[(PostgreSQL)]
    TR --> DB
```

TaskService invokes `UserService.findUser()` when creating tasks, updating tasks or filtering tasks by user ID.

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
|   |   |       |
|   |   |       |-- service/
|   |   |       |   |-- UserService.java
|   |   |       |   |-- TaskService.java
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
|   |   |       |   |
|   |   |       |   |-- response/
|   |   |       |       |-- UserResponse.java
|   |   |       |       |-- TaskResponse.java
|   |   |       |       |-- ErrorResponse.java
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
|   |
|   |-- test/
|
|-- database/
|   |-- email_unique_index.sql
|
|-- postman/
|   |-- task_management_api.postman_collection.json
|   |-- task_management_api_demo_due_date.postman_collection.json
|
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

## 9. Installation and Setup

### Step 1: Clone the Repository

```bash
git clone <repository-url>
cd task-management-api
```

Replace `<repository-url>` with the actual GitHub repository URL.

### Step 2: Create the Database

Execute the following SQL command in PostgreSQL:

```sql
CREATE DATABASE task_management_db;
```

### Step 3: Configure Environment Variables

Set the PostgreSQL username and password as environment variables.

Windows PowerShell:

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"
```

Linux or macOS:

```bash
export DB_USERNAME=postgres
export DB_PASSWORD=your_password
```

Database credentials should not be hardcoded or committed to the repository.

### Step 4: Configure application.properties

The application uses PostgreSQL and runs on port 8080.

Example configuration:

```properties
spring.application.name=task-management-api

server.port=8080

spring.datasource.url=jdbc:postgresql://localhost:5433/task_management_db
spring.datasource.username=${DB_USERNAME}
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

### Step 6: Build the Application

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
.\mvnw.cmd spring-boot:run
```

Linux or macOS:

```bash
./mvnw spring-boot:run
```

The application will be available at:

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
| GET | /api/tasks | Get all tasks | 200 |
| GET | /api/tasks/{id} | Get task by ID | 200 |
| PUT | /api/tasks/{id} | Update task | 200 |
| DELETE | /api/tasks/{id} | Delete task | 204 |

### Task Filtering

The GET tasks endpoint supports optional query parameters.

| Endpoint | Description |
|---|---|
| /api/tasks?status=PENDING | Filter by status |
| /api/tasks?status=IN_PROGRESS | Filter by status |
| /api/tasks?status=COMPLETED | Filter completed tasks |
| /api/tasks?userId=1 | Filter by user |
| /api/tasks?status=PENDING&userId=1 | Filter by status and user |

The application provides 11 REST API endpoints, including the nested user-task endpoint. Filtering is implemented using query parameters on the existing GET tasks endpoint.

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
    "email": "rishwanth@gmail.com"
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
[
    {
        "id": 1,
        "title": "Learn Spring Boot",
        "description": "Complete REST API implementation",
        "status": "IN_PROGRESS",
        "dueDate": "2026-12-25",
        "userId": 1
    }
]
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

Email addresses are normalized to lowercase before storage.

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
| 404 Not Found | Resource does not exist |
| 405 Method Not Allowed | Unsupported HTTP method |
| 409 Conflict | Duplicate email or business conflict |
| 415 Unsupported Media Type | Unsupported request content type |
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

Full stack traces for expected client errors are enabled for development and training purposes. Production deployments should use an appropriate logging policy to reduce excessive logging and avoid exposing sensitive input values.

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

The project includes Postman collections for API verification and demonstration.

### Automated Testing Collection

```
postman/task_management_api.postman_collection.json
```

The automated collection uses dynamically generated test email addresses, captured resource IDs and response assertions.

It covers:

- User CRUD operations.
- Task CRUD operations.
- Task filtering.
- Input validation.
- Duplicate email prevention.
- Resource not found scenarios.
- Business conflicts.
- Cleanup operations.

The automated collection must include valid due dates in existing task creation and update requests to remain compatible with the latest API.

### Hardcoded Demonstration Collection

```
postman/task_management_api_demo_due_date.postman_collection.json
```

The demonstration collection uses fixed request values, fixed resource IDs, readable email addresses and simple HTTP status assertions.

It uses Rishwanth and Rishi as demonstration users and contains task due dates.

It also includes tests for:

- Missing due date.
- Null due date.
- Invalid date format.
- Missing due date during task update.

### Running the Demonstration Collection

1. Start PostgreSQL.
2. Complete the database migration if required.
3. Start the Spring Boot application.
4. Prepare an empty demonstration database.
5. Import the demonstration collection into Postman.
6. Open the Collection Runner.
7. Run the requests in their configured order.
8. Verify the HTTP status assertions.
9. Verify the stored records in PostgreSQL.

### Resetting the Demonstration Database

The hardcoded collection assumes that resource IDs begin at 1.

Execute the following command only on a disposable local demonstration database:

```sql
TRUNCATE TABLE tasks, users RESTART IDENTITY;
```

**Warning:** This permanently removes existing records once committed and resets the associated identity sequences.

This command is not required for normal application usage.

Disable the Cleanup folder in Postman if records need to remain available for database demonstrations.

### Verify Database Records

```sql
SELECT * FROM users ORDER BY id;

SELECT * FROM tasks ORDER BY id;
```

To retrieve tasks along with their assigned users:

```sql
SELECT
    t.id,
    t.title,
    t.status,
    t.due_date,
    u.name AS assigned_user,
    u.email
FROM tasks t
JOIN users u ON t.user_id = u.id
ORDER BY t.id;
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

Pull requests are reviewed before merging into the main branch.

## 20. Current Scope and Future Enhancements

The current implementation focuses on core REST API development, relational database design, service-layer architecture, validation and error handling.

Potential future enhancements include:

- Unit and integration testing.
- Authentication and authorization using Spring Security.
- Pagination and sorting.
- Swagger/OpenAPI documentation.
- Automated database migrations.
- CI/CD integration.
- SonarQube code quality analysis.
- React frontend integration.
- Production deployment.

These enhancements are outside the scope of the current implementation.

## 21. Project Summary

The Task Management API demonstrates the implementation of a structured backend application using Spring Boot and PostgreSQL.

It includes RESTful CRUD operations, relational entity mapping, mandatory task due dates, task filtering, service-to-service communication, transaction management, DTO mapping, input validation and centralized exception handling.

The application is designed to be simple, maintainable, extensible and suitable for learning enterprise backend development practices.

---

**Project:** Task Management API

**Organization:** Growfin

**Purpose:** Backend Development Intern Training — Mini Project 1
