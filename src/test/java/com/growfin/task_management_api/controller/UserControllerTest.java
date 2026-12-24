package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.request.UserRequest;
import com.growfin.task_management_api.dto.request.UserCreateRequest;
import com.growfin.task_management_api.dto.response.UserResponse;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.enums.TaskStatus;
import com.growfin.task_management_api.exception.GlobalExceptionHandler;
import com.growfin.task_management_api.exception.ResourceNotFoundException;
import com.growfin.task_management_api.exception.DuplicateEmailException;
import com.growfin.task_management_api.exception.ConflictException;
import com.growfin.task_management_api.service.UserService;
import com.growfin.task_management_api.service.TaskService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import com.growfin.task_management_api.config.SecurityConfig;
import com.growfin.task_management_api.security.SecurityErrorHandler;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.dao.DataIntegrityViolationException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, SecurityErrorHandler.class})
class UserControllerTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private UserService userService;
    @MockitoBean private TaskService taskService;
    private static final String URL = "/api/users";
    private static final String VALID = "{\"name\":\"Rahul\",\"email\":\"rahul@gmail.com\",\"password\":\"test-password\"}";
    private static final String VALID_UPDATE = "{\"name\":\"Rahul\",\"email\":\"rahul@gmail.com\"}";
    private UserResponse response() { return new UserResponse(1L, "Rahul", "rahul@gmail.com"); }

    // Test 057: Create User With Valid Body Should Return201.
    @Test
    void createUser_WithValidBody_ShouldReturn201() throws Exception {
        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(response());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated()).andExpect(header().string("Location", URL + "/1"))
                .andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.name").value("Rahul"))
                .andExpect(jsonPath("$.email").value("rahul@gmail.com"));
        verify(userService).createUser(argThat(r -> r.getName().equals("Rahul") && r.getEmail().equals("rahul@gmail.com")));
    }
    // Test 058: Get All Users Should Return200.
    @Test
    void getAllUsers_ShouldReturn200() throws Exception {
        when(userService.getAllUsers()).thenReturn(List.of(response()));
        mvc.perform(get(URL).with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(1));
        verify(userService).getAllUsers();
    }

    // Test 059: Get User By Id Should Return200.
    @Test
    void getUserById_ShouldReturn200() throws Exception {
        when(userService.getUserById(1L)).thenReturn(response());
        mvc.perform(get(URL + "/1").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1));
        verify(userService).getUserById(1L);
    }
    // Test 060: Update User Should Return200.
    @Test
    void updateUser_ShouldReturn200() throws Exception {
        when(userService.updateUser(eq(1L), any(UserRequest.class), eq(1L))).thenReturn(new UserResponse(1L, "Updated", "rahul@gmail.com"));
        mvc.perform(put(URL + "/1").with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(VALID_UPDATE.replace("Rahul", "Updated")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Updated"));
        verify(userService).updateUser(eq(1L), argThat(r -> r.getName().equals("Updated")), eq(1L));
    }
    // Test 061: Delete User Should Return204.
    @Test
    void deleteUser_ShouldReturn204() throws Exception {
        mvc.perform(delete(URL + "/1").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(userService).deleteUser(1L, 1L);
    }
    // Test 062: Get User Tasks Should Return200.
    @Test
    void getUserTasks_ShouldReturn200() throws Exception {
        when(taskService.getAllTasks(null, 1L)).thenReturn(List.of(new TaskResponse(10L, "Task", null,
                TaskStatus.PENDING, LocalDate.of(2026, 12, 20), 1L)));
        mvc.perform(get(URL + "/1/tasks").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isOk()).andExpect(jsonPath("$[0].userId").value(1));
        verify(taskService).getAllTasks(null, 1L);
        verifyNoInteractions(userService);
    }

    // Test 063: Get User Tasks With Missing User Should Return404.
    @Test
    void getUserTasks_WithMissingUser_ShouldReturn404() throws Exception {
        when(taskService.getAllTasks(null, 999L)).thenThrow(new ResourceNotFoundException("User not found"));
        mvc.perform(get(URL + "/999/tasks").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isNotFound());
    }

    // Test 064: Create User With Duplicate Email Should Return409.
    @Test
    void createUser_WithDuplicateEmail_ShouldReturn409() throws Exception {
        when(userService.createUser(any(UserCreateRequest.class))).thenThrow(new DuplicateEmailException("Email already exists"));
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Email already exists"));
    }

    // Test 065: Delete User With Assigned Tasks Should Return409.
    @Test
    void deleteUser_WithAssignedTasks_ShouldReturn409() throws Exception {
        doThrow(new ConflictException("Cannot delete user with assigned tasks")).when(userService).deleteUser(1L, 1L);
        mvc.perform(delete(URL + "/1").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Cannot delete user with assigned tasks"));
    }
    // Test 066: Create User With Database Constraint Violation Should Return Safe409.
    @Test
    void createUser_WithDatabaseConstraintViolation_ShouldReturnSafe409() throws Exception {
        when(userService.createUser(any(UserCreateRequest.class))).thenThrow(new DataIntegrityViolationException("internal SQL"));
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Operation violates a database constraint"));
    }

    static Stream<Arguments> invalidBodies() {
        return Stream.of(
                Arguments.of(VALID.replace("\"Rahul\"", "null"), "name"),

                Arguments.of(VALID.replace("Rahul", "   "), "name"),
                Arguments.of(VALID.replace("Rahul", "x".repeat(101)), "name"),
                Arguments.of(VALID.replace("\"rahul@gmail.com\"", "null"), "email"),

                Arguments.of(VALID.replace("rahul@gmail.com", ""), "email"),
                Arguments.of(VALID.replace("rahul@gmail.com", "invalid"), "email"),
                Arguments.of(VALID.replace("rahul@gmail.com", "rahul@yahoo.com"), "email"),
                Arguments.of(VALID.replace("rahul@gmail.com", "x".repeat(246) + "@gmail.com"), "email"));
    }
    // Test 067: Create User With Invalid Fields Should Return400.
    @ParameterizedTest
    @MethodSource("invalidBodies")
    void createUser_WithInvalidFields_ShouldReturn400(String body, String field) throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors." + field).isString());
        verifyNoInteractions(userService, taskService);
    }
    // Test 068: Create User With Maximum Name Length And Uppercase Gmail Should Return201.
    @Test
    void createUser_WithMaximumNameLengthAndUppercaseGmail_ShouldReturn201() throws Exception {
        when(userService.createUser(any(UserCreateRequest.class))).thenReturn(response());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                .content(VALID.replace("Rahul", "x".repeat(100)).replace("rahul@gmail.com", "RAHUL@GMAIL.COM")))
                .andExpect(status().isCreated());
        verify(userService).createUser(argThat(r -> r.getName().length() == 100 && r.getEmail().equals("RAHUL@GMAIL.COM")));
    }
    // Test 069: Update User With Invalid Email Should Return400.
    @Test
    void updateUser_WithInvalidEmail_ShouldReturn400() throws Exception {
        mvc.perform(put(URL + "/1").with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(VALID_UPDATE.replace("gmail.com", "yahoo.com")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.email").isString());
        verifyNoInteractions(userService, taskService);
    }
    // Test 070: Get User By Id With Invalid Id Should Return400.
    @ParameterizedTest
    @ValueSource(strings = {"0", "abc"})
    void getUserById_WithInvalidId_ShouldReturn400(String id) throws Exception {
        mvc.perform(get(URL + "/" + id).with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isBadRequest());
        verifyNoInteractions(userService, taskService);
    }
}
