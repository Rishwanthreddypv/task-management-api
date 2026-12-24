package com.growfin.task_management_api;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;


// Loads the entire Spring Boot application context.
//
// useMainMethod = ALWAYS ensures that Spring Boot
// executes the actual main() method during startup.

@SpringBootTest(
        useMainMethod = SpringBootTest.UseMainMethod.ALWAYS
)

// Uses the isolated PostgreSQL test database.
@ActiveProfiles("test")
class TaskManagementApiApplicationTests extends com.growfin.task_management_api.support.TestJwtKeys {

    // Verifies that the application starts successfully.
    //
    // If Spring cannot initialize its beans, repositories,
    // database connection or configuration, this test fails.

    @Test
    void contextLoads() {
        // Successful context initialization is the assertion.
    }
}