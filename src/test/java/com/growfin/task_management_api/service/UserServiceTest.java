package com.growfin.task_management_api.service;
import com.growfin.task_management_api.entity.User;
import com.growfin.task_management_api.dto.request.UserCreateRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.growfin.task_management_api.dto.response.UserResponse;
import com.growfin.task_management_api.repository.UserRepository;
import com.growfin.task_management_api.repository.TaskRepository;
import com.growfin.task_management_api.mapper.UserMapper;
import com.growfin.task_management_api.exception.ResourceNotFoundException;
import com.growfin.task_management_api.exception.DuplicateEmailException;
import com.growfin.task_management_api.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UserService userService;
    private UserCreateRequest request;
    private User user;
    private User savedUser;
    private UserResponse expectedResponse;

    @BeforeEach
    void setUp() {
        request = new UserCreateRequest();
        request.setName("Rahul");
        request.setPassword("test-password");
        request.setEmail("rahul@gmail.com");
        user = new User(
                "Rahul",
                "rahul@gmail.com"
        );
        savedUser = new User(
                "Rahul",
                "rahul@gmail.com"
        );
        savedUser.setId(1L);
        expectedResponse = new UserResponse(
                1L,
                "Rahul",
                "rahul@gmail.com"
        );
    }

    // Test 016: Create User With Valid Request Should Return User.
    @Test
    void createUser_WithValidRequest_ShouldReturnUser() {
        when(userRepository.existsByEmailIgnoreCase(
                "rahul@gmail.com"
        )).thenReturn(false);
        when(userMapper.toEntity(request)).thenReturn(user);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("bcrypt-test-hash");
        when(userRepository.save(user)).thenReturn(savedUser);
        when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);
        UserResponse result =
                userService.createUser(request);
        assertSame(expectedResponse, result);
        assertEquals("bcrypt-test-hash", user.getPasswordHash());
        verify(userRepository).existsByEmailIgnoreCase("rahul@gmail.com");
        verify(userMapper).toEntity(request);
        verify(userRepository).save(user);
        verify(userMapper).toResponse(savedUser);
        verifyNoInteractions(taskRepository);
    }

    // Test 017: Create User With Case Insensitive Duplicate Email Should Throw Exception.
    @Test
    void createUser_WithCaseInsensitiveDuplicateEmail_ShouldThrowException() {
        request.setEmail("  RAHUL@gmail.com  ");
        when(userRepository.existsByEmailIgnoreCase(
                "RAHUL@gmail.com"
        )).thenReturn(true);
        DuplicateEmailException exception = assertThrows(
                DuplicateEmailException.class,
                () -> userService.createUser(request)
        );
        assertEquals(
                "Email already exists",
                exception.getMessage()
        );
        verify(userRepository).existsByEmailIgnoreCase("RAHUL@gmail.com");
        verify(userRepository, never()).save(any());
        verifyNoInteractions(userMapper);
        verifyNoInteractions(taskRepository);
    }

    // Test 018: Get All Users When Users Exist Should Return All Users.
    @Test
    void getAllUsers_WhenUsersExist_ShouldReturnAllUsers() {
        User secondUser = new User(
                "Arun",
                "arun@gmail.com"
        );
        secondUser.setId(2L);
        UserResponse secondResponse = new UserResponse(
                2L,
                "Arun",
                "arun@gmail.com"
        );
        when(userRepository.findAll()).thenReturn(List.of(savedUser, secondUser));
        when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);
        when(userMapper.toResponse(secondUser)).thenReturn(secondResponse);
        List<UserResponse> result =
                userService.getAllUsers();
        assertEquals(2, result.size());
        assertSame(expectedResponse, result.get(0));
        assertSame(secondResponse, result.get(1));
        verify(userRepository).findAll();
        verify(userMapper).toResponse(savedUser);
        verify(userMapper).toResponse(secondUser);
        verifyNoInteractions(taskRepository);
    }

    // Test 019: Get All Users When No Users Exist Should Return Empty List.
    @Test
    void getAllUsers_WhenNoUsersExist_ShouldReturnEmptyList() {
        when(userRepository.findAll()).thenReturn(List.of());
        List<UserResponse> result =
                userService.getAllUsers();
        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(userRepository).findAll();
        verifyNoInteractions(userMapper);
        verifyNoInteractions(taskRepository);
    }

    // Test 020: Get User By Id With Existing Id Should Return User.
    @Test
    void getUserById_WithExistingId_ShouldReturnUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(savedUser));
        when(userMapper.toResponse(savedUser)).thenReturn(expectedResponse);
        UserResponse result =
                userService.getUserById(1L);
        assertSame(expectedResponse, result);
        verify(userRepository).findById(1L);
        verify(userMapper).toResponse(savedUser);
        verifyNoInteractions(taskRepository);
    }

    // Test 021: Get User By Id With Nonexistent Id Should Throw Exception.
    @Test
    void getUserById_WithNonexistentId_ShouldThrowException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUserById(999L)
        );
        assertEquals(
                "User not found with id: 999",
                exception.getMessage()
        );
        verify(userRepository).findById(999L);
        verifyNoInteractions(userMapper);
        verifyNoInteractions(taskRepository);
    }

    // Test 022: Update User With Valid Request Should Return Updated User.
    @Test
    void updateUser_WithValidRequest_ShouldReturnUpdatedUser() {
        request.setName("Rahul Kumar");
        request.setEmail("updated@gmail.com");
        User updatedUser = new User(
                "Rahul Kumar",
                "updated@gmail.com"
        );
        updatedUser.setId(1L);
        UserResponse updatedResponse = new UserResponse(
                1L,
                "Rahul Kumar",
                "updated@gmail.com"
        );
        when(userRepository.findById(1L)).thenReturn(Optional.of(savedUser));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot(
                "updated@gmail.com", 1L
        )).thenReturn(false);
        when(userRepository.save(savedUser)).thenReturn(updatedUser);
        when(userMapper.toResponse(updatedUser)).thenReturn(updatedResponse);
        UserResponse result =
                userService.updateUser(1L, request, 1L);
        assertSame(updatedResponse, result);
        verify(userRepository).findById(1L);
        verify(userRepository).existsByEmailIgnoreCaseAndIdNot("updated@gmail.com", 1L);
        verify(userMapper).updateEntity(savedUser, request);
        verify(userRepository).save(savedUser);
        verify(userMapper).toResponse(updatedUser);
        verifyNoInteractions(taskRepository);
    }

    // Test 023: Update User With Nonexistent Id Should Throw Exception.
    @Test
    void updateUser_WithNonexistentId_ShouldThrowException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> userService.updateUser(999L, request, 1L)
        );
        assertEquals(
                "User not found with id: 999",
                exception.getMessage()
        );
        verify(userRepository).findById(999L);
        verifyNoMoreInteractions(userRepository);
        verifyNoInteractions(userMapper);
        verifyNoInteractions(taskRepository);
    }

    // Test 024: Update User With Duplicate Email Should Throw Exception.
    @Test
    void updateUser_WithDuplicateEmail_ShouldThrowException() {
        request.setEmail("anotheruser@gmail.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(savedUser));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot(
                "anotheruser@gmail.com", 1L
        )).thenReturn(true);
        DuplicateEmailException exception = assertThrows(
                DuplicateEmailException.class,
                () -> userService.updateUser(1L, request, 1L)
        );
        assertEquals(
                "Email already exists",
                exception.getMessage()
        );
        verify(userRepository).findById(1L);
        verify(userRepository).existsByEmailIgnoreCaseAndIdNot("anotheruser@gmail.com", 1L);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(userMapper);
        verifyNoInteractions(taskRepository);
    }

    // Test 025: Delete User Without Assigned Tasks Should Delete User.
    @Test
    void deleteUser_WithoutAssignedTasks_ShouldDeleteUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(savedUser));
        when(taskRepository.existsByUser_Id(1L)).thenReturn(false);
        userService.deleteUser(1L, 1L);
        verify(userRepository).findById(1L);
        verify(taskRepository).existsByUser_Id(1L);
        verify(userRepository).delete(savedUser);
        verifyNoMoreInteractions(userRepository);
        verifyNoMoreInteractions(taskRepository);
        verifyNoInteractions(userMapper);
    }

    // Test 026: Delete User With Nonexistent Id Should Throw Exception.
    @Test
    void deleteUser_WithNonexistentId_ShouldThrowException() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> userService.deleteUser(999L, 1L)
        );
        assertEquals(
                "User not found with id: 999",
                exception.getMessage()
        );
        verify(userRepository).findById(999L);
        verify(userRepository, never()).delete(any());
        verifyNoInteractions(taskRepository);
        verifyNoInteractions(userMapper);
    }

    // Test 027: Delete User With Assigned Tasks Should Throw Conflict Exception.
    @Test
    void deleteUser_WithAssignedTasks_ShouldThrowConflictException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(savedUser));
        when(taskRepository.existsByUser_Id(1L)).thenReturn(true);
        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> userService.deleteUser(1L, 1L)
        );
        assertEquals(
                "Cannot delete user with assigned tasks",
                exception.getMessage()
        );
        verify(userRepository).findById(1L);
        verify(taskRepository).existsByUser_Id(1L);
        verify(userRepository, never()).delete(any());
        verifyNoMoreInteractions(taskRepository);
        verifyNoInteractions(userMapper);
    }

}
