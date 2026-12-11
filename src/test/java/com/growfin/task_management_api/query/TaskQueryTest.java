package com.growfin.task_management_api.query;

import com.growfin.task_management_api.entity.Task;
import com.growfin.task_management_api.enums.TaskStatus;
import com.growfin.task_management_api.repository.TaskRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class TaskQueryTest {

    private final TaskRepository repository = mock(TaskRepository.class);
    private final List<Task> tasks = List.of(new Task());

    // Test 113: Query without filters delegates to findAll.
    @Test
    void withoutFilters_UsesFindAll() {
        when(repository.findAll()).thenReturn(tasks);
        assertSame(tasks, new TaskQuery(null, null).execute(repository));
        verify(repository).findAll();
        verifyNoMoreInteractions(repository);
    }

    // Test 114: Query with status delegates to the status filter.
    @Test
    void statusOnly_UsesStatusFilter() {
        when(repository.findByStatus(TaskStatus.PENDING)).thenReturn(tasks);
        assertSame(tasks, new TaskQuery(TaskStatus.PENDING, null).execute(repository));
        verify(repository).findByStatus(TaskStatus.PENDING);
        verifyNoMoreInteractions(repository);
    }

    // Test 115: Query with user delegates to the owner filter.
    @Test
    void userOnly_UsesUserFilter() {
        when(repository.findByUser_Id(1L)).thenReturn(tasks);
        assertSame(tasks, new TaskQuery(null, 1L).execute(repository));
        verify(repository).findByUser_Id(1L);
        verifyNoMoreInteractions(repository);
    }

    // Test 116: Query with both filters delegates to the combined query.
    @Test
    void bothFilters_UsesCombinedFilter() {
        when(repository.findByStatusAndUser_Id(TaskStatus.COMPLETED, 1L)).thenReturn(tasks);
        assertSame(tasks, new TaskQuery(TaskStatus.COMPLETED, 1L).execute(repository));
        verify(repository).findByStatusAndUser_Id(TaskStatus.COMPLETED, 1L);
        verifyNoMoreInteractions(repository);
    }
}
