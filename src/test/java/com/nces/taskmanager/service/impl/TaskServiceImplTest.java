package com.nces.taskmanager.service.impl;

import com.nces.taskmanager.exception.ResourceNotFoundException;
import com.nces.taskmanager.exception.TaskAccessDeniedException;
import com.nces.taskmanager.model.dto.task.TaskCreateRequestDto;
import com.nces.taskmanager.model.dto.task.TaskFilterDto;
import com.nces.taskmanager.model.dto.task.TaskResponseDto;
import com.nces.taskmanager.model.dto.task.TaskUpdateRequestDto;
import com.nces.taskmanager.model.entity.Role;
import com.nces.taskmanager.model.entity.Task;
import com.nces.taskmanager.model.entity.TaskPriority;
import com.nces.taskmanager.model.entity.TaskStatus;
import com.nces.taskmanager.model.entity.User;
import com.nces.taskmanager.repository.TaskRepository;
import com.nces.taskmanager.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Test
    void createTaskShouldPersistTaskWithAuthorAndAssignee() {
        TaskCreateRequestDto request = new TaskCreateRequestDto(
                "Implement API",
                "Create auth endpoints",
                TaskStatus.IN_PROGRESS,
                TaskPriority.HIGH,
                2L
        );
        User author = user(1L, "author");
        User assignee = user(2L, "assignee");

        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(userRepository.findById(2L)).thenReturn(Optional.of(assignee));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(10L);
            task.setCreatedAt(LocalDateTime.of(2026, 4, 13, 12, 0));
            task.setUpdatedAt(LocalDateTime.of(2026, 4, 13, 12, 0));
            return task;
        });

        TaskResponseDto response = taskService.createTask(request, 1L);

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(taskCaptor.capture());

        Task savedTask = taskCaptor.getValue();
        assertEquals("Implement API", savedTask.getTitle());
        assertEquals(author, savedTask.getAuthor());
        assertEquals(assignee, savedTask.getAssignee());
        assertEquals(TaskStatus.IN_PROGRESS, savedTask.getStatus());
        assertEquals(TaskPriority.HIGH, savedTask.getPriority());

        assertEquals(10L, response.id());
        assertEquals("author", response.author().username());
        assertEquals("assignee", response.assignee().username());
    }

    @Test
    void getTaskByIdShouldThrowWhenTaskDoesNotExist() {
        when(taskRepository.findWithUsersById(99L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> taskService.getTaskById(99L)
        );

        assertEquals("Task with id=99 not found", exception.getMessage());
    }

    @Test
    void updateTaskShouldRejectNonAuthorAndNonAdmin() {
        User author = user(1L, "author");
        Task task = task(100L, author, null);
        TaskUpdateRequestDto request = new TaskUpdateRequestDto(
                "Updated title",
                "Updated description",
                TaskStatus.DONE,
                TaskPriority.MEDIUM,
                null
        );

        when(taskRepository.findWithUsersById(100L)).thenReturn(Optional.of(task));

        TaskAccessDeniedException exception = assertThrows(
                TaskAccessDeniedException.class,
                () -> taskService.updateTask(100L, request, 5L, false)
        );

        assertEquals("Only task author or admin can modify this task", exception.getMessage());
    }

    @Test
    void deleteTaskShouldAllowAdminToDeleteForeignTask() {
        User author = user(1L, "author");
        Task task = task(100L, author, null);

        when(taskRepository.findWithUsersById(100L)).thenReturn(Optional.of(task));

        taskService.deleteTask(100L, 999L, true);

        verify(taskRepository).delete(task);
    }

    @Test
    void getTasksShouldMapRepositoryResults() {
        User author = user(1L, "author");
        User assignee = user(2L, "assignee");
        Task task = task(100L, author, assignee);

        when(taskRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(Sort.class)))
                .thenReturn(List.of(task));

        List<TaskResponseDto> tasks = taskService.getTasks(new TaskFilterDto(TaskStatus.TODO, 1L, 2L));

        assertEquals(1, tasks.size());
        assertEquals(100L, tasks.getFirst().id());
        assertEquals("author", tasks.getFirst().author().username());
        assertEquals("assignee", tasks.getFirst().assignee().username());
    }

    @Test
    void createTaskShouldAllowNullAssignee() {
        TaskCreateRequestDto request = new TaskCreateRequestDto(
                "Implement API",
                "Create auth endpoints",
                TaskStatus.TODO,
                TaskPriority.LOW,
                null
        );
        User author = user(1L, "author");

        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(11L);
            task.setCreatedAt(LocalDateTime.now());
            task.setUpdatedAt(LocalDateTime.now());
            return task;
        });

        TaskResponseDto response = taskService.createTask(request, 1L);

        assertEquals(11L, response.id());
        assertNull(response.assignee());
    }

    private User user(Long id, String username) {
        return User.builder()
                .id(id)
                .username(username)
                .email(username + "@example.com")
                .password("encoded")
                .role(Role.USER)
                .build();
    }

    private Task task(Long id, User author, User assignee) {
        Task task = Task.builder()
                .id(id)
                .title("Task title")
                .description("Task description")
                .status(TaskStatus.TODO)
                .priority(TaskPriority.MEDIUM)
                .author(author)
                .assignee(assignee)
                .build();
        task.setCreatedAt(LocalDateTime.of(2026, 4, 13, 12, 0));
        task.setUpdatedAt(LocalDateTime.of(2026, 4, 13, 12, 5));
        return task;
    }
}
