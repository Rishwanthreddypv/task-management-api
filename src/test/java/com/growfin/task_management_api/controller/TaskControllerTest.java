package com.growfin.task_management_api.controller;

import com.growfin.task_management_api.dto.request.TaskRequest;
import com.growfin.task_management_api.dto.response.TaskResponse;
import com.growfin.task_management_api.enums.TaskStatus;
import com.growfin.task_management_api.exception.GlobalExceptionHandler;
import com.growfin.task_management_api.exception.ResourceNotFoundException;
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
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class, SecurityErrorHandler.class})
class TaskControllerTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private TaskService taskService;

    private static final String URL = "/api/tasks";
    private static final String VALID = """
            {"title":"Learn testing","description":"Write tests","status":"PENDING",
             "dueDate":"2026-12-20","userId":1}
            """;
    private TaskResponse response() {
        return new TaskResponse(10L, "Learn testing", "Write tests", TaskStatus.PENDING,
                LocalDate.of(2026, 12, 20), 1L);
    }

    // Test 038: Create Task With Valid Body Should Return201.
    @Test
    void createTask_WithValidBody_ShouldReturn201() throws Exception {
        when(taskService.createTask(any(TaskRequest.class))).thenReturn(response());
        mvc.perform(post(URL).with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", URL + "/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Learn testing"))
                .andExpect(jsonPath("$.description").value("Write tests"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-20"))
                .andExpect(jsonPath("$.userId").value(1));
        verify(taskService).createTask(argThat(r -> r.getUserId().equals(1L)
                && r.getTitle().equals("Learn testing")
                && r.getDueDate().equals(LocalDate.of(2026, 12, 20))
                && r.getStatus() == TaskStatus.PENDING));
    }

    // Test 039: Get All Tasks Without Filters Should Return200.
    @Test
    void getAllTasks_WithoutFilters_ShouldReturn200() throws Exception {
        when(taskService.getAllTasks(null, null)).thenReturn(List.of(response()));
        mvc.perform(get(URL).with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10));
        verify(taskService).getAllTasks(null, null);
    }

    static Stream<Arguments> filters() {
        return Stream.of(Arguments.of("?status=PENDING", TaskStatus.PENDING, null),
                Arguments.of("?userId=1", null, 1L),
                Arguments.of("?status=PENDING&userId=1", TaskStatus.PENDING, 1L));
    }
    // Test 040: Get All Tasks With Filters Should Forward Parameters.
    @ParameterizedTest
    @MethodSource("filters")
    void getAllTasks_WithFilters_ShouldForwardParameters(String query, TaskStatus state, Long userId) throws Exception {
        when(taskService.getAllTasks(state, userId)).thenReturn(List.of(response()));
        mvc.perform(get(URL + query).with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
        verify(taskService).getAllTasks(state, userId);
    }

    // Test 041: Get Task By Id With Existing Id Should Return200.
    @Test
    void getTaskById_WithExistingId_ShouldReturn200() throws Exception {
        when(taskService.getTaskById(10L)).thenReturn(response());
        mvc.perform(get(URL + "/10").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.dueDate").value("2026-12-20"));
        verify(taskService).getTaskById(10L);
    }

    // Test 042: Update Task With Valid Body Should Return200.
    @Test
    void updateTask_WithValidBody_ShouldReturn200() throws Exception {
        when(taskService.updateTask(eq(10L), any(TaskRequest.class), eq(1L))).thenReturn(response());
        mvc.perform(put(URL + "/10").with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(10));
        verify(taskService).updateTask(eq(10L), argThat(r -> r.getDueDate().equals(LocalDate.of(2026, 12, 20))), eq(1L));
    }

    // Test 043: Delete Task With Existing Id Should Return204.
    @Test
    void deleteTask_WithExistingId_ShouldReturn204() throws Exception {
        mvc.perform(delete(URL + "/10").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(taskService).deleteTask(10L, 1L);
    }

    // Test 044: Get Task By Id With Missing Id Should Return404.
    @Test
    void getTaskById_WithMissingId_ShouldReturn404() throws Exception {
        when(taskService.getTaskById(999L)).thenThrow(new ResourceNotFoundException("Task not found with id: 999"));
        mvc.perform(get(URL + "/999").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Task not found with id: 999"))
                .andExpect(jsonPath("$.path").value(URL + "/999"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    static Stream<Arguments> invalidBodies() {
        return Stream.of(

                Arguments.of(VALID.replace("\"Learn testing\"", "\"   \""), "title"),

                Arguments.of(VALID.replace("Learn testing", "x".repeat(151)), "title"),
                Arguments.of(VALID.replace("Write tests", "x".repeat(1001)), "description"),
                Arguments.of(VALID.replace("\"2026-12-20\"", "null"), "dueDate"),

                Arguments.of(VALID.replace("\"userId\":1", "\"userId\":null"), "userId"),

                Arguments.of(VALID.replace("\"userId\":1", "\"userId\":0"), "userId"));
    }
    // Test 045: Create Task With Invalid Fields Should Return400.
    @ParameterizedTest
    @MethodSource("invalidBodies")
    void createTask_WithInvalidFields_ShouldReturn400(String body, String field) throws Exception {
        mvc.perform(post(URL).with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors." + field).isString());
        verifyNoInteractions(taskService);
    }

    // Test 046: Create Task With Maximum Lengths And Past Date Should Return201.
    @Test
    void createTask_WithMaximumLengthsAndPastDate_ShouldReturn201() throws Exception {
        when(taskService.createTask(any(TaskRequest.class))).thenReturn(response());
        String body = VALID.replace("Learn testing", "x".repeat(150))
                .replace("Write tests", "x".repeat(1000)).replace("2026-12-20", "2000-01-01");
        mvc.perform(post(URL).with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        verify(taskService).createTask(argThat(r -> r.getTitle().length() == 150
                && r.getDescription().length() == 1000 && r.getDueDate().equals(LocalDate.of(2000, 1, 1))));
    }
    // Test 047: Create Task With Omitted Status And Description Should Accept Defaults.
    @Test
    void createTask_WithOmittedStatusAndDescription_ShouldAcceptDefaults() throws Exception {
        when(taskService.createTask(any(TaskRequest.class))).thenReturn(response());
        String body = "{\"title\":\"Task\",\"dueDate\":\"2026-12-20\",\"userId\":1}";
        mvc.perform(post(URL).with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        verify(taskService).createTask(argThat(r -> r.getStatus() == TaskStatus.PENDING && r.getDescription() == null));
    }
    // Test 048: Update Task With Missing Due Date Should Return400.
    @Test
    void updateTask_WithMissingDueDate_ShouldReturn400() throws Exception {
        mvc.perform(put(URL + "/10").with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON)
                .content(VALID.replace("\"dueDate\":\"2026-12-20\",", "")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.dueDate").value("Due date is required"));
        verifyNoInteractions(taskService);
    }

    // Test 049: Create Task With Invalid Status Should Return400.
    @Test
    void createTask_WithInvalidStatus_ShouldReturn400() throws Exception {
        mvc.perform(post(URL).with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(VALID.replace("PENDING", "UNKNOWN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid status. Allowed values are: PENDING, IN_PROGRESS, COMPLETED"));
        verifyNoInteractions(taskService);
    }
    // Test 050: Create Task With Invalid Date Should Return400.
    @Test
    void createTask_WithInvalidDate_ShouldReturn400() throws Exception {
        mvc.perform(post(URL).with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.APPLICATION_JSON).content(VALID.replace("2026-12-20", "not-a-date")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Invalid or malformed request body"));
        verifyNoInteractions(taskService);
    }

    // Test 051: Get All Tasks With Invalid Status Should Return400.
    @Test
    void getAllTasks_WithInvalidStatus_ShouldReturn400() throws Exception {
        mvc.perform(get(URL).with(jwt().jwt(j -> j.subject("1"))).param("status", "UNKNOWN")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid status. Allowed values are: PENDING, IN_PROGRESS, COMPLETED"));
        verifyNoInteractions(taskService);
    }
    // Test 052: Get Task By Id With Nonnumeric Id Should Return400.
    @Test
    void getTaskById_WithNonnumericId_ShouldReturn400() throws Exception {
        mvc.perform(get(URL + "/abc").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for parameter: id"));
        verifyNoInteractions(taskService);
    }
    // Test 053: Get Task By Id With Nonpositive Id Should Return400.
    @ParameterizedTest
    @ValueSource(strings = {"0"})
    void getTaskById_WithNonpositiveId_ShouldReturn400(String id) throws Exception {
        mvc.perform(get(URL + "/" + id).with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isBadRequest());
        verifyNoInteractions(taskService);
    }
    // Test 054: Get All Tasks With Nonpositive User Id Should Return400.
    @ParameterizedTest
    @ValueSource(strings = {"0"})
    void getAllTasks_WithNonpositiveUserId_ShouldReturn400(String id) throws Exception {
        mvc.perform(get(URL).with(jwt().jwt(j -> j.subject("1"))).param("userId", id)).andExpect(status().isBadRequest());
        verifyNoInteractions(taskService);
    }

    // Test 055: Unsupported Method Should Return405.
    @Test
    void unsupportedMethod_ShouldReturn405() throws Exception {
        mvc.perform(patch(URL + "/10").with(jwt().jwt(j -> j.subject("1")))).andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"));
        verifyNoInteractions(taskService);
    }
    // Test 056: Unsupported Content Type Should Return415.
    @Test
    void unsupportedContentType_ShouldReturn415() throws Exception {
        mvc.perform(post(URL).with(jwt().jwt(j -> j.subject("1"))).contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(taskService);
    }

}
