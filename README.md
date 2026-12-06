# Task Management API

A RESTful backend application developed using Spring Boot and
PostgreSQL for managing users and their assigned tasks.

## Features

- Complete User CRUD operations.
- Complete Task CRUD operations.
- Task assignment and reassignment.
- Many-to-one relationship between tasks and users.
- Task filtering by status and assigned user.
- Request validation using Jakarta Bean Validation.
- Centralized exception handling.
- Case-insensitive email uniqueness.
- PostgreSQL database integration.
- Transaction management and application logging.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java | Programming language |
| Spring Boot | Backend framework |
| Spring MVC | REST API development |
| Spring Data JPA | Database access |
| Hibernate | Object-relational mapping |
| PostgreSQL | Relational database |
| Jakarta Bean Validation | Request validation |
| Maven | Build and dependency management |
| SLF4J | Application logging |
| Postman | API testing |
| Git and GitHub | Version control |

Refer to pom.xml for the exact Java, Spring Boot and dependency
versions used in this project.

## Application Architecture

The application follows a layered architecture to separate
HTTP communication, business logic and database operations.

```mermaid
flowchart TD
    A[Client / Postman] --> B[Controller]
    B --> C[Service]
    C --> D[Repository]
    D --> E[(PostgreSQL)]
    C <--> F[Mapper]
    F --- G[Request and Response DTOs]
    D --- H[JPA Entities]
    B -. Exceptions .-> I[Global Exception Handler]
    C -. Exceptions .-> I
    I --> A
```

### Layer Responsibilities

| Layer | Responsibility |
|---|---|
| Controller | Handles HTTP requests and responses |
| Service | Implements business logic and transactions |
| Repository | Performs database operations |
| Entity | Represents persistent database objects |
| DTO | Defines API request and response structures |
| Mapper | Converts between entities and DTOs |
| Exception | Provides centralized error handling |
| Enum | Defines allowed task statuses |

## Project Structure

```text
src/main/java/com/growfin/task_management_api/
├── controller/
│   ├── UserController.java
│   └── TaskController.java
├── service/
│   ├── UserService.java
│   └── TaskService.java
├── repository/
│   ├── UserRepository.java
│   └── TaskRepository.java
├── entity/
│   ├── User.java
│   └── Task.java
├── dto/
│   ├── request/
│   │   ├── UserRequest.java
│   │   └── TaskRequest.java
│   └── response/
│       ├── UserResponse.java
│       ├── TaskResponse.java
│       └── ErrorResponse.java
├── mapper/
│   ├── UserMapper.java
│   └── TaskMapper.java
├── enums/
│   └── TaskStatus.java
└── exception/
    ├── ResourceNotFoundException.java
    ├── DuplicateEmailException.java
    ├── ConflictException.java
    ├── InvalidTaskStatusException.java
    └── GlobalExceptionHandler.java
```

## Database Design

The application uses two relational database tables:
users and tasks.

```mermaid
erDiagram
    USERS ||--o{ TASKS : assigned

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
| description | VARCHAR(1000) | Optional |
| status | VARCHAR(20) | NOT NULL |
| user_id | BIGINT | Foreign key, NOT NULL |

### Relationships

- One user can have zero or multiple tasks.
- Every task must belong to exactly one existing user.
- The tasks.user_id column references users.id.
- Deleting a task does not delete its assigned user.
- Users with assigned tasks cannot be deleted.

### Database Indexes

| Index | Column / Expression | Purpose |
|---|---|---|
| Primary key indexes | id | Efficient primary key lookup |
| Unique email index | email | Prevent duplicate emails |
| idx_tasks_user_id | user_id | Optimize user-based filtering |
| idx_tasks_status | status | Support status-based filtering |
| idx_users_email_lower | LOWER(email) | Enforce case-insensitive uniqueness |

PostgreSQL may use these indexes depending on query conditions
and the database query planner.

The case-insensitive expression index requires executing the
SQL script provided in the database directory.

## Prerequisites

- JDK compatible with the version specified in pom.xml.
- PostgreSQL.
- Git.
- Postman (for manual API testing).

The Maven Wrapper is included in the repository, so a separate
Maven installation is not required.

## Getting Started

### 1. Clone the Repository

```bash
git clone https://github.com/Rishwanthreddypv/task-management-api
cd task-management-api
```

### 2. Create the PostgreSQL Database

Execute the following SQL command:

```sql
CREATE DATABASE task_management_db;
```

### 3. Configure Database Credentials

Set the required environment variables.

Windows PowerShell:

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_database_password"
```

Linux/macOS:

```bash
export DB_USERNAME="postgres"
export DB_PASSWORD="your_database_password"
```

The application reads these credentials through environment
variables instead of storing passwords directly in source code.

### 4. Run the Application

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

The application runs at:

```text
http://localhost:8080
```

Hibernate creates or updates the database schema using the
configured ddl-auto setting.

The update setting is intended for local development.
Production applications should use versioned database migrations.

### 5. Configure Case-Insensitive Email Uniqueness

After starting the application and creating the database tables,
execute the SQL script:

```text
database/email_unique_index.sql
```

Alternatively, execute:

```sql
CREATE UNIQUE INDEX IF NOT EXISTS
    idx_users_email_lower
ON users (LOWER(email));
```

If existing case-insensitive duplicate emails are present,
resolve them before creating the index.

## API Documentation

Base URL:

```text
http://localhost:8080
```

### User Endpoints

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| POST | /api/users | Create a user | 201 |
| GET | /api/users | Retrieve all users | 200 |
| GET | /api/users/{id} | Retrieve a user | 200 |
| PUT | /api/users/{id} | Update a user | 200 |
| DELETE | /api/users/{id} | Delete a user | 204 |
| GET | /api/users/{id}/tasks | Retrieve a user's tasks | 200 |

### Create User

POST /api/users

Request:

```json
{
    "name": "Rahul",
    "email": "rahul@gmail.com"
}
```

Response — 201 Created:

```json
{
    "id": 1,
    "name": "Rahul",
    "email": "rahul@gmail.com"
}
```

### Update User

PUT /api/users/1

Request:

```json
{
    "name": "Rahul Kumar",
    "email": "rahul@gmail.com"
}
```

Response — 200 OK:

```json
{
    "id": 1,
    "name": "Rahul Kumar",
    "email": "rahul@gmail.com"
}
```

### Delete User

DELETE /api/users/1

Response — 204 No Content.

A user with assigned tasks cannot be deleted.
Such requests return 409 Conflict.

### Task Endpoints

| Method | Endpoint | Description | Success Status |
|---|---|---|---|
| POST | /api/tasks | Create a task | 201 |
| GET | /api/tasks | Retrieve or filter tasks | 200 |
| GET | /api/tasks/{id} | Retrieve a task | 200 |
| PUT | /api/tasks/{id} | Update a task | 200 |
| DELETE | /api/tasks/{id} | Delete a task | 204 |

### Create Task

POST /api/tasks

Request:

```json
{
    "title": "Learn Spring Boot",
    "description": "Implement REST API",
    "status": "PENDING",
    "userId": 1
}
```

Response — 201 Created:

```json
{
    "id": 1,
    "title": "Learn Spring Boot",
    "description": "Implement REST API",
    "status": "PENDING",
    "userId": 1
}
```

The userId must refer to an existing user.

### Update Task

PUT /api/tasks/1

Request:

```json
{
    "title": "Learn Spring Boot",
    "description": "REST API completed",
    "status": "COMPLETED",
    "userId": 1
}
```

Response — 200 OK:

```json
{
    "id": 1,
    "title": "Learn Spring Boot",
    "description": "REST API completed",
    "status": "COMPLETED",
    "userId": 1
}
```

PUT replaces the editable task fields. An omitted description
becomes null, and an omitted or null status defaults to PENDING.

Tasks can be reassigned by providing another existing user's ID.

### Task Status

The following status values are supported:

- PENDING
- IN_PROGRESS
- COMPLETED

The default status is PENDING.

Invalid status names and numeric enum values in JSON requests
are rejected.

### Task Filtering

Filter tasks using optional query parameters.

| Request | Description |
|---|---|
| GET /api/tasks | Retrieve all tasks |
| GET /api/tasks?status=PENDING | Filter by status |
| GET /api/tasks?userId=1 | Filter by user |
| GET /api/tasks?status=COMPLETED&userId=1 | Combined filtering |
| GET /api/users/1/tasks | Retrieve tasks assigned to a user |

Filtering is performed at the database level using Spring
Data JPA derived query methods.

An existing user with no matching tasks returns an empty array.

```json
[]
```

Filtering by a nonexistent user returns 404 Not Found.

## Input Validation

### User Validation

| Field | Rule |
|---|---|
| name | Required, nonblank, maximum 100 characters |
| email | Required, valid email format, maximum 255 characters |

Email addresses are normalized to lowercase before persistence.

Duplicate emails are rejected using case-insensitive comparison.

### Task Validation

| Field | Rule |
|---|---|
| title | Required, nonblank, maximum 150 characters |
| description | Optional, maximum 1000 characters |
| status | Valid TaskStatus enum value |
| userId | Required, positive, must reference an existing user |

Path and query ID parameters must be positive numbers when provided.

## Error Handling

The application uses custom exceptions and
@RestControllerAdvice to provide centralized error handling.

### HTTP Status Codes

| Status Code | Description |
|---|---|
| 200 OK | Successful retrieval or update |
| 201 Created | Resource successfully created |
| 204 No Content | Resource successfully deleted |
| 400 Bad Request | Invalid input or malformed request |
| 404 Not Found | Resource or endpoint not found |
| 405 Method Not Allowed | Unsupported HTTP method |
| 409 Conflict | Business or database constraint violation |
| 415 Unsupported Media Type | Unsupported request content type |
| 500 Internal Server Error | Unexpected application failure |

### Example Validation Error

```json
{
    "timestamp": "2026-12-06T10:30:00",
    "status": 400,
    "error": "Bad Request",
    "message": "Validation failed",
    "path": "/api/users",
    "fieldErrors": {
        "name": "Name is required",
        "email": "Invalid email format"
    }
}
```

### Example Resource Not Found Error

```json
{
    "timestamp": "2026-12-06T10:30:00",
    "status": 404,
    "error": "Not Found",
    "message": "User not found with id: 999",
    "path": "/api/users/999",
    "fieldErrors": null
}
```

Internal exception details and stack traces are not returned
by the custom exception handler.

Unexpected failures are logged on the server for debugging.

## Business Rules

1. User email addresses must be unique.
2. Tasks must be assigned to an existing user.
3. Users with assigned tasks cannot be deleted.
4. Deleting tasks must not delete users.
5. Task statuses must belong to the supported enum values.
6. Tasks can be reassigned to another existing user.

## Design Decisions

### Layered Architecture

Separates responsibilities and improves maintainability
and testability.

### Constructor Dependency Injection

Dependencies are provided through constructors instead of
field injection, making dependencies explicit.

### Request and Response DTOs

Separate API contracts from database entities and prevent
unnecessary exposure of persistence-layer information.

### Mapper Components

Centralize object conversion and reduce repeated mapping code.

### Many-to-One Relationship

Models the association between multiple tasks and one user
using JPA and a database foreign key.

### Lazy Loading

The Task-to-User association uses FetchType.LAZY to avoid
unnecessary loading of related entity data.

### Transaction Management

Service-layer transactions maintain database consistency.
Read operations use read-only transactions.

### Database-Level Filtering

Derived query methods retrieve matching tasks directly from
the database rather than filtering all records in Java memory.

### Centralized Exception Handling

Provides consistent error responses and avoids repetitive
exception-handling logic in controllers.

### Logging

SLF4J is used to log important operations, business conflicts
and unexpected failures.

## API Testing

A Postman collection is available at:

```text
postman/Task Management API.postman_collection.json
```

Import the collection into Postman and configure:

```text
baseUrl = http://localhost:8080
```

Create users before creating tasks. Use the actual IDs returned
by the API when testing operations on existing resources.

Manual test scenarios include:

- User CRUD operations.
- Task CRUD operations.
- Task status updates and reassignment.
- Status-based and user-based filtering.
- Combined filtering.
- Duplicate email handling.
- Invalid request validation.
- Missing resource handling.
- User deletion conflicts.
- Unsupported HTTP methods and content types.
- Database persistence.

## Build

Windows:

```powershell
.\mvnw.cmd clean package
```

Linux/macOS:

```bash
./mvnw clean package
```

## Git Workflow

Development was organized into feature branches and
pull requests.

| PR | Feature Branch | Scope |
|---|---|---|
| 1 | feature/database-setup | Database configuration and entities |
| 2 | feature/user-management | User CRUD |
| 3 | feature/task-management | Task CRUD |
| 4 | feature/task-filtering | Task search and filtering |
| 5 | feature/error-handling | Validation and error handling |
| 6 | docs/project-documentation | Documentation and API testing |

## Project Scope

This project focuses on REST API development, relational
database design, validation and layered backend architecture.

Authentication, authorization, frontend integration,
comprehensive automated testing and CI/CD pipelines are
outside the scope of this implementation.