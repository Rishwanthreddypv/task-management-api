# Task Management API testing

Run the complete suite against the isolated PostgreSQL test database.

```powershell
Remove-Item Env:SPRING_DATASOURCE_URL -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_DATASOURCE_USERNAME -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_DATASOURCE_PASSWORD -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
$env:TEST_DB_USERNAME = "postgres"
$env:TEST_DB_PASSWORD = (Get-Credential -UserName $env:TEST_DB_USERNAME).GetNetworkCredential().Password
$env:TEST_DB_PORT = "5433"
mvn clean verify
```

The test profile uses `task_management_test_db` and Hibernate create-drop. Never point it at the development or production database. Focused MVC tests use authenticated mock JWT principals with the security filter chain enabled. Full integration tests generate their own RSA key pair and exercise real signed tokens. No JWT production keys are required.

All Mini Project 2 test scenarios are retained, including mapper, service, controller, repository, exception and integration behavior. Mini Project 3 adds authentication and authorization coverage.

Verification reports are under `target/surefire-reports/` and `target/site/jacoco/`. The Maven verify phase requires 100% line, branch and instruction coverage. The Excel test catalog describes the original numbered scenarios. For gateway and Postman verification see Section 28 of the main README.
