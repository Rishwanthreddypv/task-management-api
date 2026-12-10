# Growfin Mini Project 2 — mapper through repository tests

These files add eight test classes and one test configuration. They do not replace the existing 34 service tests or change production code. Generated against the supplied src ZIP and Spring Boot 4.2.0 pom.xml. Each class includes comments about the paths being tested. Compile and execute locally; this package has not been run against your Java 27 Maven/PostgreSQL environment.

## Copy into project

Extract the ZIP into a temporary directory and merge its `src/test` folder into the existing project's `src/test` folder. Keep your existing service tests and JaCoCo configuration. No new dependency should be needed for the code in this bundle with your current test starters.

## Execute in stages (PowerShell)

```powershell
.\mvnw.cmd test "-Dtest=TaskMapperTest,UserMapperTest,TaskStatusTest"
.\mvnw.cmd test "-Dtest=TaskControllerTest,UserControllerTest,GlobalExceptionHandlerTest"
```

## Repository tests — separate, disposable PostgreSQL database

In pgAdmin, create a new empty database named `task_management_test_db`, on your local PostgreSQL instance (port 5433 by default). Use credentials for an account allowed to create/drop tables in this database. Prefer a dedicated test-only account with no access to important databases. Do not run the tests against your existing `task_management_db`. The included `application-test.properties` uses Hibernate `create-drop`, which creates/drops tables in the disposable test database. `@DataJpaTest` rolls back each test's transaction. Identity sequences need not reset; no test assumes generated IDs are 1 or 2.

Set environment variables in PowerShell (replace the username and password with your local test credentials):

```powershell
$env:TEST_DB_USERNAME="your_test_username"
$credential = Get-Credential -UserName $env:TEST_DB_USERNAME -Message "Enter the test database password"
$env:TEST_DB_PASSWORD=$credential.GetNetworkCredential().Password
$env:TEST_DB_PORT="5433"
.\mvnw.cmd test "-Dtest=TaskRepositoryTest,UserRepositoryTest"
```

The case-insensitive expression index test explicitly installs the documented `LOWER(email)` index in its own test transaction. It tests that SQL behavior, not whether the index has already been installed in the development database. The exact original database script was not included in the src ZIP. The ordinary unique constraint and derived repository queries are tested separately.

## Generate combined coverage report

```powershell
.\mvnw.cmd clean verify "-Dtest=TaskServiceTest,UserServiceTest,TaskMapperTest,UserMapperTest,TaskStatusTest,TaskControllerTest,UserControllerTest,GlobalExceptionHandlerTest,TaskRepositoryTest,UserRepositoryTest"
Start-Process .\target\site\jacoco\index.html
```

The command intentionally excludes the existing full-context test until a safe test profile is configured for it. Do not run unrestricted `mvn test` yet if that test still points at the normal database. Full integration tests and GitHub Actions are the next stage. Never commit real passwords to GitHub. The uploaded application.properties snapshot contained hardcoded credentials; remove any such credentials from tracked configuration before pushing and rotate them if already exposed.

## Test scope

- Mapper tests execute the real mapping methods, defaults, normalization, and field changes.
- Enum tests verify all supported status values and invalid input.
- MVC tests exercise HTTP status, JSON, headers, validation, filtering parameter binding and error handling with mocked services.
- Direct exception handler tests exercise rare defensive and framework error branches; these are complementary to MVC tests.
- Repository tests exercise real PostgreSQL queries, identity generation, persisted fields, foreign keys, unique constraints and null constraints. Flush forces checks within each test, and clear prevents Hibernate's first-level cache from masking reads.

100% measured coverage is a target, not a result claimed by this package. Review JaCoCo after executing it and add tests for meaningful uncovered behavior. Full API persistence, transaction rollback across service boundaries, and startup coverage are still pending.
