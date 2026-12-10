package com.growfin.task_management_api.repository;
import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.enums.TaskStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class UserRepositoryTest {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TaskRepository taskRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    private User saveUser(String name, String email) {
        return userRepository.saveAndFlush(
                new User(name, email)
        );
    }

    // Test 094: Save And Find By Id Should Persist User Fields.
    @Test
    void saveAndFindById_ShouldPersistUserFields() {
        User saved = saveUser(
                "Rahul",
                "rahul@gmail.com"
        );
        assertNotNull(saved.getId());
        entityManager.clear();
        User found = userRepository
                .findById(saved.getId()).orElseThrow();
        assertEquals("Rahul", found.getName());
        assertEquals(
                "rahul@gmail.com",
                found.getEmail()
        );
    }

    // Test 095: Exists By Email Ignore Case Should Detect Case Variants.
    @Test
    void existsByEmailIgnoreCase_ShouldDetectCaseVariants() {
        saveUser(
                "Rahul",
                "rahul@gmail.com"
        );
        assertTrue(
                userRepository.existsByEmailIgnoreCase(
                        "RAHUL@GMAIL.COM"
                )
        );
        assertTrue(
                userRepository.existsByEmailIgnoreCase(
                        "rahul@gmail.com"
                )
        );
        assertFalse(
                userRepository.existsByEmailIgnoreCase(
                        "missing@gmail.com"
                )
        );
    }

    // Test 096: Exists By Email Ignore Case And Id Not Should Exclude Current User.
    @Test
    void existsByEmailIgnoreCaseAndIdNot_ShouldExcludeCurrentUser() {
        User first = saveUser(
                "Rahul",
                "rahul@gmail.com"
        );
        saveUser(
                "Arun",
                "arun@gmail.com"
        );
        assertFalse(
                userRepository.existsByEmailIgnoreCaseAndIdNot(
                        "RAHUL@GMAIL.COM",
                        first.getId()
                )
        );
        assertTrue(
                userRepository.existsByEmailIgnoreCaseAndIdNot(
                        "ARUN@GMAIL.COM",
                        first.getId()
                )
        );
        assertFalse(
                userRepository.existsByEmailIgnoreCaseAndIdNot(
                        "new@gmail.com",
                        first.getId()
                )
        );
    }

    // Test 097: Save User With Duplicate Email Should Violate Unique Constraint.
    @Test
    void saveUser_WithDuplicateEmail_ShouldViolateUniqueConstraint() {
        saveUser(
                "Rahul",
                "rahul@gmail.com"
        );
        assertThrows(
                DataIntegrityViolationException.class,
                () -> saveUser(
                        "Another",
                        "rahul@gmail.com"
                )
        );
    }

    // Test 098: Save User With Case Variant Should Violate Expression Index When Installed.
    @Test
    void saveUser_WithCaseVariant_ShouldViolateExpressionIndexWhenInstalled() {
        entityManager.createNativeQuery(
                "CREATE UNIQUE INDEX IF NOT EXISTS " +
                "idx_users_email_lower ON users (LOWER(email))"
        ).executeUpdate();
        saveUser(
                "Rahul",
                "rahul@gmail.com"
        );
        assertThrows(
                DataIntegrityViolationException.class,
                () -> saveUser(
                        "Another",
                        "RAHUL@GMAIL.COM"
                )
        );
    }

    // Test 099: Update User Should Persist Changes.
    @Test
    void updateUser_ShouldPersistChanges() {
        User user = saveUser(
                "Old",
                "old@gmail.com"
        );
        Long id = user.getId();
        user.setName("Updated");
        user.setEmail("updated@gmail.com");
        userRepository.saveAndFlush(user);
        entityManager.clear();
        User found = userRepository
                .findById(id).orElseThrow();
        assertEquals(id, found.getId());
        assertEquals("Updated", found.getName());
        assertEquals(
                "updated@gmail.com",
                found.getEmail()
        );
    }

    // Test 100: Delete User Without Tasks Should Remove Row.
    @Test
    void deleteUser_WithoutTasks_ShouldRemoveRow() {
        User user = saveUser(
                "Rahul",
                "rahul@gmail.com"
        );
        Long id = user.getId();
        userRepository.delete(user);
        userRepository.flush();
        entityManager.clear();
        assertTrue(
                userRepository.findById(id).isEmpty()
        );
    }

    // Test 101: Execute SQL DELETE through JdbcTemplate; PostgreSQL must reject deletion of a referenced user.
    @Test
    void deleteUser_WithTasks_ShouldViolateForeignKey() {
        User user = saveUser(
                "Rahul",
                "rahul@gmail.com"
        );
        Long userId = user.getId();
        Task task = new Task(
                "Task",
                null,
                TaskStatus.PENDING,
                LocalDate.of(2026, 12, 20),
                user
        );
        taskRepository.saveAndFlush(task);
        entityManager.clear();
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        "DELETE FROM users WHERE id = ?",
                        userId
                )
        );
    }

    // Test 102: Save User With Null Name Should Reject Persistence.
    @Test
    void saveUser_WithNullName_ShouldRejectPersistence() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> saveUser(
                        null,
                        "rahul@gmail.com"
                )
        );
    }

    // Test 103: Save User With Null Email Should Reject Persistence.
    @Test
    void saveUser_WithNullEmail_ShouldRejectPersistence() {
        assertThrows(
                DataIntegrityViolationException.class,
                () -> saveUser(
                        "Rahul",
                        null
                )
        );
    }
}
