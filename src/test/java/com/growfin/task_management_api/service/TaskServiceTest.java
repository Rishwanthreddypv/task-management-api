package com.growfin.task_management_api.service;
import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.enums.TaskStatus;
import com.growfin.task_management_api.repository.TaskRepository;
import com.growfin.task_management_api.mapper.TaskMapper;
import com.growfin.task_management_api.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserLookup userLookup;
    @Mock
    private TaskMapper taskMapper;
    @InjectMocks
    private TaskService taskService;
    private User user;
    private TaskRequest request;
    private Task task;
    private Task savedTask;
    private TaskResponse expectedResponse;
    private LocalDate dueDate;

    @BeforeEach
    void setUp() {
        dueDate = LocalDate.of(2026, 12, 20);
        user = new User("Rahul", "rahul@gmail.com");
        user.setId(1L);
        request = new TaskRequest();
        request.setTitle("Learn Spring Boot");
        request.setDescription("Complete unit testing");
        request.setStatus(TaskStatus.PENDING);
        request.setDueDate(dueDate);
        request.setUserId(1L);
        task = new Task(
                request.getTitle(),
                request.getDescription(),
                request.getStatus(),
                dueDate,
                user
        );
        savedTask = new Task(
                request.getTitle(),
                request.getDescription(),
                request.getStatus(),
                dueDate,
                user
        );
        savedTask.setId(10L);
        expectedResponse = new TaskResponse(
                10L,
                "Learn Spring Boot",
                "Complete unit testing",
                TaskStatus.PENDING,
                dueDate,
                1L
        );
    }

    // Test 001: Create Task With Existing User Should Return Task.
    @Test
    void createTask_WithExistingUser_ShouldReturnTask() {
        when(userLookup.findUser(1L)).thenReturn(user);
        when(taskMapper.toEntity(request, user)).thenReturn(task);
        when(taskRepository.save(task)).thenReturn(savedTask);
        when(taskMapper.toResponse(savedTask)).thenReturn(expectedResponse);
        TaskResponse result = taskService.createTask(request);
        assertSame(expectedResponse, result);
        verify(userLookup).findUser(1L);
        verify(taskMapper).toEntity(request, user);
        verify(taskRepository).save(task);
        verify(taskMapper).toResponse(savedTask);
    }

    // Test 002: Create Task With Nonexistent User Should Throw Exception.
    @Test
    void createTask_WithNonexistentUser_ShouldThrowException() {
        request.setUserId(999L);
        when(userLookup.findUser(999L)).thenThrow(new ResourceNotFoundException("User not found with id: 999"));
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.createTask(request)
        );
        assertEquals(
                "User not found with id: 999",
                exception.getMessage()
        );
        verify(userLookup).findUser(999L);
        verify(taskRepository, never()).save(any());
        verifyNoInteractions(taskMapper);
    }

    // Test 003: Get All Tasks Without Filters Should Return All Tasks.
    @Test
    void getAllTasks_WithoutFilters_ShouldReturnAllTasks() {
        when(taskRepository.findAll()).thenReturn(List.of(savedTask));
        when(taskMapper.toResponse(savedTask)).thenReturn(expectedResponse);
        List<TaskResponse> result =
                taskService.getAllTasks(null, null);
        assertEquals(1, result.size());
        assertSame(expectedResponse, result.get(0));
        verify(taskRepository).findAll();
        verify(taskMapper).toResponse(savedTask);
        verifyNoInteractions(userLookup);
        verifyNoMoreInteractions(taskRepository);
    }

    // Test 004: Get All Tasks With Status Should Return Matching Tasks.
    @Test
    void getAllTasks_WithStatus_ShouldReturnMatchingTasks() {
        when(taskRepository.findByStatus(TaskStatus.PENDING)).thenReturn(List.of(savedTask));
        when(taskMapper.toResponse(savedTask)).thenReturn(expectedResponse);
        List<TaskResponse> result =
                taskService.getAllTasks(TaskStatus.PENDING, null);
        assertEquals(1, result.size());
        assertSame(expectedResponse, result.get(0));
        verify(taskRepository).findByStatus(TaskStatus.PENDING);
        verify(taskMapper).toResponse(savedTask);
        verifyNoInteractions(userLookup);
        verifyNoMoreInteractions(taskRepository);
    }

    // Test 005: Get All Tasks With User Id Should Return User Tasks.
    @Test
    void getAllTasks_WithUserId_ShouldReturnUserTasks() {
        when(userLookup.findUser(1L)).thenReturn(user);
        when(taskRepository.findByUser_Id(1L)).thenReturn(List.of(savedTask));
        when(taskMapper.toResponse(savedTask)).thenReturn(expectedResponse);
        List<TaskResponse> result =
                taskService.getAllTasks(null, 1L);
        assertEquals(1, result.size());
        assertSame(expectedResponse, result.get(0));
        verify(userLookup).findUser(1L);
        verify(taskRepository).findByUser_Id(1L);
        verify(taskMapper).toResponse(savedTask);
        verifyNoMoreInteractions(taskRepository);
    }

    // Test 006: Get All Tasks With Both Filters Should Return Matching Tasks.
    @Test
    void getAllTasks_WithBothFilters_ShouldReturnMatchingTasks() {
        when(userLookup.findUser(1L)).thenReturn(user);
        when(taskRepository.findByStatusAndUser_Id(
                TaskStatus.PENDING, 1L
        )).thenReturn(List.of(savedTask));
        when(taskMapper.toResponse(savedTask)).thenReturn(expectedResponse);
        List<TaskResponse> result =
                taskService.getAllTasks(TaskStatus.PENDING, 1L);
        assertEquals(1, result.size());
        assertSame(expectedResponse, result.get(0));
        verify(userLookup).findUser(1L);
        verify(taskRepository).findByStatusAndUser_Id(TaskStatus.PENDING, 1L);
        verify(taskMapper).toResponse(savedTask);
        verifyNoMoreInteractions(taskRepository);
    }

    // Test 007: Get All Tasks When No Tasks Match Should Return Empty List.
    @Test
    void getAllTasks_WhenNoTasksMatch_ShouldReturnEmptyList() {
        when(userLookup.findUser(1L)).thenReturn(user);
        when(taskRepository.findByStatusAndUser_Id(
                TaskStatus.COMPLETED, 1L
        )).thenReturn(List.of());
        List<TaskResponse> result =
                taskService.getAllTasks(TaskStatus.COMPLETED, 1L);
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(userLookup).findUser(1L);
        verify(taskRepository).findByStatusAndUser_Id(TaskStatus.COMPLETED, 1L);
        verifyNoInteractions(taskMapper);
        verifyNoMoreInteractions(taskRepository);
    }

    // Test 008: Get All Tasks With Nonexistent User Should Throw Exception.
    @Test
    void getAllTasks_WithNonexistentUser_ShouldThrowException() {
        when(userLookup.findUser(999L)).thenThrow(new ResourceNotFoundException("User not found with id: 999"));
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getAllTasks(null, 999L)
        );
        assertEquals(
                "User not found with id: 999",
                exception.getMessage()
        );
        verify(userLookup).findUser(999L);
        verifyNoInteractions(taskRepository);
        verifyNoInteractions(taskMapper);
    }

    // Test 009: Get Task By Id With Existing Id Should Return Task.
    @Test
    void getTaskById_WithExistingId_ShouldReturnTask() {
        when(taskRepository.findById(10L)).thenReturn(Optional.of(savedTask));
        when(taskMapper.toResponse(savedTask)).thenReturn(expectedResponse);
        TaskResponse result = taskService.getTaskById(10L);
        assertSame(expectedResponse, result);
        verify(taskRepository).findById(10L);
        verify(taskMapper).toResponse(savedTask);
        verifyNoInteractions(userLookup);
    }

    // Test 010: Get Task By Id With Nonexistent Id Should Throw Exception.
    @Test
    void getTaskById_WithNonexistentId_ShouldThrowException() {
        when(taskRepository.findById(999L)).thenReturn(Optional.empty());
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTaskById(999L)
        );
        assertEquals(
                "Task not found with id: 999",
                exception.getMessage()
        );
        verify(taskRepository).findById(999L);
        verifyNoInteractions(taskMapper);
        verifyNoInteractions(userLookup);
    }

    // Test 011: Update Task With Nonexistent Task Should Throw Exception.
    @Test
    void updateTask_WithNonexistentTask_ShouldThrowException() {
        when(taskRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.updateTask(999L, request, 1L)
        );
        assertEquals(
                "Task not found with id: 999",
                exception.getMessage()
        );
        verify(taskRepository).findByIdForUpdate(999L);
        verify(taskRepository, never()).save(any());
        verifyNoInteractions(userLookup);
        verifyNoInteractions(taskMapper);
    }

    // Test 012: Update Task With Nonexistent User Should Throw Exception.
    @Test
    void updateTask_WithNonexistentUser_ShouldThrowException() {
        request.setUserId(999L);
        when(taskRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(savedTask));
        when(userLookup.findUser(999L)).thenThrow(new ResourceNotFoundException("User not found with id: 999"));
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.updateTask(10L, request, 1L)
        );
        assertEquals(
                "User not found with id: 999",
                exception.getMessage()
        );
        verify(taskRepository).findByIdForUpdate(10L);
        verify(userLookup).findUser(999L);
        verify(taskRepository, never()).save(any());
        verifyNoInteractions(taskMapper);
    }

    // Test 013: Update task title, status, due date and owner; verify mapper and repository calls.
    @Test
    void updateTask_WithDifferentUser_ShouldReassignTask() {
        User newUser = new User(
                "Arun",
                "arun@gmail.com"
        );
        newUser.setId(2L);
        request.setUserId(2L);
        request.setTitle("Updated Task");
        request.setStatus(TaskStatus.IN_PROGRESS);
        LocalDate newDueDate = dueDate.plusDays(5);
        request.setDueDate(newDueDate);
        Task reassignedTask = new Task(
                request.getTitle(),
                request.getDescription(),
                request.getStatus(),
                newDueDate,
                newUser
        );
        reassignedTask.setId(10L);
        TaskResponse reassignedResponse = new TaskResponse(
                10L,
                request.getTitle(),
                request.getDescription(),
                request.getStatus(),
                newDueDate,
                2L
        );
        when(taskRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(savedTask));
        when(userLookup.findUser(2L)).thenReturn(newUser);
        when(taskRepository.save(savedTask)).thenReturn(reassignedTask);
        when(taskMapper.toResponse(reassignedTask)).thenReturn(reassignedResponse);
        TaskResponse result =
                taskService.updateTask(10L, request, 1L);
        assertSame(reassignedResponse, result);
        assertEquals(2L, result.getUserId());
        assertEquals(newDueDate, result.getDueDate());
        verify(taskRepository).findByIdForUpdate(10L);
        verify(userLookup).findUser(2L);
        verify(userLookup, never()).findUser(1L);
        verify(taskMapper).updateEntity(savedTask, request, newUser);
        verify(taskRepository).save(savedTask);
        verify(taskMapper).toResponse(reassignedTask);
    }

    // Test 014: Delete Task With Existing Id Should Delete Task.
    @Test
    void deleteTask_WithExistingId_ShouldDeleteTask() {
        when(taskRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(savedTask));
        taskService.deleteTask(10L, 1L);
        verify(taskRepository).findByIdForUpdate(10L);
        verify(taskRepository).delete(savedTask);
        verifyNoMoreInteractions(taskRepository);
        verifyNoInteractions(taskMapper);
        verifyNoInteractions(userLookup);
    }

    // Test 015: Delete Task With Nonexistent Id Should Throw Exception.
    @Test
    void deleteTask_WithNonexistentId_ShouldThrowException() {
        when(taskRepository.findByIdForUpdate(999L)).thenReturn(Optional.empty());
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.deleteTask(999L, 1L)
        );
        assertEquals(
                "Task not found with id: 999",
                exception.getMessage()
        );
        verify(taskRepository).findByIdForUpdate(999L);
        verify(taskRepository, never()).delete(any());
        verifyNoInteractions(taskMapper);
        verifyNoInteractions(userLookup);
    }
}
