package com.growfin.task_management_api.repository;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.enums.TaskStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TaskRepositoryTest {
    @Autowired private TaskRepository taskRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManager entityManager;

    private User user1;
    private User user2;
    private final LocalDate date = LocalDate.of(2026, 12, 20);

    @BeforeEach
    void setUp() {
        user1 = userRepository.saveAndFlush(new User("Rahul", "rahul@gmail.com"));
        user2 = userRepository.saveAndFlush(new User("Arun", "arun@gmail.com"));
    }

    private Task saveTask(String title, TaskStatus status, User user) {
        return taskRepository.saveAndFlush(new Task(title, "Description", status, date, user));
    }

    private void assertIds(List<Task> actual, Task... expected) {
        assertEquals(expected.length, actual.size());
        var actualIds = actual.stream().map(Task::getId).collect(java.util.stream.Collectors.toSet());
        var expectedIds = java.util.Arrays.stream(expected).map(Task::getId)
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(expectedIds, actualIds);
    }

    // Test 081: Save And Find By Id Should Persist All Task Fields.
    @Test
    void saveAndFindById_ShouldPersistAllTaskFields() {
        Task saved = saveTask("Task A", TaskStatus.IN_PROGRESS, user1);
        Long id = saved.getId();
        assertNotNull(id);
        entityManager.clear();
        Task found = taskRepository.findById(id).orElseThrow();
        assertEquals("Task A", found.getTitle());
        assertEquals("Description", found.getDescription());
        assertEquals(TaskStatus.IN_PROGRESS, found.getStatus());
        assertEquals(date, found.getDueDate());
        assertEquals(user1.getId(), found.getUser().getId());
    }

    // Test 082: Find By Status Should Return Only Matching Tasks.
    @Test
    void findByStatus_ShouldReturnOnlyMatchingTasks() {
        Task first = saveTask("A", TaskStatus.PENDING, user1);
        Task second = saveTask("B", TaskStatus.PENDING, user2);
        saveTask("C", TaskStatus.COMPLETED, user1);
        assertIds(taskRepository.findByStatus(TaskStatus.PENDING), first, second);
    }

    // Test 083: Find By User Id Should Return Only Assigned Tasks.
    @Test
    void findByUserId_ShouldReturnOnlyAssignedTasks() {
        Task first = saveTask("A", TaskStatus.PENDING, user1);
        Task second = saveTask("B", TaskStatus.COMPLETED, user1);
        saveTask("C", TaskStatus.PENDING, user2);
        assertIds(taskRepository.findByUser_Id(user1.getId()), first, second);
    }

    // Test 084: Find By Status And User Id Should Apply Both Conditions.
    @Test
    void findByStatusAndUserId_ShouldApplyBothConditions() {
        Task matching = saveTask("A", TaskStatus.PENDING, user1);
        saveTask("B", TaskStatus.COMPLETED, user1);
        saveTask("C", TaskStatus.PENDING, user2);
        assertIds(taskRepository.findByStatusAndUser_Id(TaskStatus.PENDING, user1.getId()), matching);
    }

    // Test 085: Filters With No Matches Should Return Empty Lists.
    @Test
    void filters_WithNoMatches_ShouldReturnEmptyLists() {
        saveTask("A", TaskStatus.PENDING, user1);
        assertTrue(taskRepository.findByStatus(TaskStatus.COMPLETED).isEmpty());
        assertTrue(taskRepository.findByUser_Id(user2.getId()).isEmpty());
        assertTrue(taskRepository.findByStatusAndUser_Id(TaskStatus.COMPLETED, user1.getId()).isEmpty());
    }

    // Test 086: Exists By User Id Should Detect Assigned And Unassigned Users.
    @Test
    void existsByUserId_ShouldDetectAssignedAndUnassignedUsers() {
        saveTask("A", TaskStatus.PENDING, user1);
        assertTrue(taskRepository.existsByUser_Id(user1.getId()));
        assertFalse(taskRepository.existsByUser_Id(user2.getId()));
    }

    // Test 087: Update Task Should Persist Changed Fields And New Owner.
    @Test
    void updateTask_ShouldPersistChangedFieldsAndNewOwner() {
        Task task = saveTask("Old", TaskStatus.PENDING, user1);
        Long id = task.getId();
        task.setTitle("Updated");
        task.setDescription(null);
        task.setStatus(TaskStatus.COMPLETED);
        task.setDueDate(date.plusDays(2));
        task.setUser(user2);
        taskRepository.saveAndFlush(task);
        entityManager.clear();
        Task found = taskRepository.findById(id).orElseThrow();
        assertEquals("Updated", found.getTitle());
        assertNull(found.getDescription());
        assertEquals(TaskStatus.COMPLETED, found.getStatus());
        assertEquals(date.plusDays(2), found.getDueDate());
        assertEquals(user2.getId(), found.getUser().getId());
        assertFalse(taskRepository.existsByUser_Id(user1.getId()));
    }

    // Test 088: Delete Task Should Remove Persisted Row.
    @Test
    void deleteTask_ShouldRemovePersistedRow() {
        Task task = saveTask("A", TaskStatus.PENDING, user1);
        Long id = task.getId();
        taskRepository.delete(task);
        taskRepository.flush();
        entityManager.clear();
        assertTrue(taskRepository.findById(id).isEmpty());
        assertFalse(taskRepository.existsByUser_Id(user1.getId()));
    }

    // Test 089: Save Task With Null Due Date Should Reject Persistence.
    @Test
    void saveTask_WithNullDueDate_ShouldRejectPersistence() {
        Task task = new Task("A", null, TaskStatus.PENDING, null, user1);
        assertThrows(DataIntegrityViolationException.class, () -> taskRepository.saveAndFlush(task));
    }
    // Test 090: Save Task With Null Title Should Reject Persistence.
    @Test
    void saveTask_WithNullTitle_ShouldRejectPersistence() {
        Task task = new Task(null, null, TaskStatus.PENDING, date, user1);
        assertThrows(DataIntegrityViolationException.class, () -> taskRepository.saveAndFlush(task));
    }
    // Test 091: Save Task With Null Status Should Reject Persistence.
    @Test
    void saveTask_WithNullStatus_ShouldRejectPersistence() {
        Task task = new Task("A", null, null, date, user1);
        assertThrows(DataIntegrityViolationException.class, () -> taskRepository.saveAndFlush(task));
    }
    // Test 092: Save Task Without User Should Reject Persistence.
    @Test
    void saveTask_WithoutUser_ShouldRejectPersistence() {
        Task task = new Task("A", null, TaskStatus.PENDING, date, null);
        assertThrows(DataIntegrityViolationException.class, () -> taskRepository.saveAndFlush(task));
    }

    // Test 093: Insert Task With Missing User Should Violate Foreign Key.
    @Test
    void insertTask_WithMissingUser_ShouldViolateForeignKey() {
        Long missingId = user2.getId();
        userRepository.delete(user2);
        userRepository.flush();
        entityManager.clear();
        User missingUser = entityManager.getReference(User.class, missingId);
        Task task = new Task("A", null, TaskStatus.PENDING, date, missingUser);
        assertThrows(DataIntegrityViolationException.class, () -> taskRepository.saveAndFlush(task));
    }
}
