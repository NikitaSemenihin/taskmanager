package com.nces.taskmanager.service.impl;

import com.nces.taskmanager.exception.ResourceNotFoundException;
import com.nces.taskmanager.exception.TaskAccessDeniedException;
import com.nces.taskmanager.model.dto.task.TaskCreateRequestDto;
import com.nces.taskmanager.model.dto.task.TaskFilterDto;
import com.nces.taskmanager.model.dto.task.TaskResponseDto;
import com.nces.taskmanager.model.dto.task.TaskUpdateRequestDto;
import com.nces.taskmanager.model.dto.user.UserResponseDto;
import com.nces.taskmanager.model.entity.Task;
import com.nces.taskmanager.model.entity.User;
import com.nces.taskmanager.repository.TaskRepository;
import com.nces.taskmanager.repository.UserRepository;
import com.nces.taskmanager.repository.specification.TaskSpecifications;
import com.nces.taskmanager.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public TaskResponseDto createTask(TaskCreateRequestDto request, Long authorId) {
        User author = getUserOrThrow(authorId);
        User assignee = request.assigneeId() == null ? null : getUserOrThrow(request.assigneeId());

        Task task = Task.builder()
                .title(request.title())
                .description(request.description())
                .status(request.status())
                .priority(request.priority())
                .author(author)
                .assignee(assignee)
                .build();

        Task savedTask = taskRepository.save(task);
        return toTaskResponse(savedTask);
    }

    @Override
    public TaskResponseDto getTaskById(Long taskId) {
        Task task = taskRepository.findWithUsersById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task with id=%d not found".formatted(taskId)));

        return toTaskResponse(task);
    }

    @Override
    public List<TaskResponseDto> getTasks(TaskFilterDto filter) {
        Specification<Task> specification = Specification
                .where(TaskSpecifications.withAuthorAndAssignee())
                .and(TaskSpecifications.hasStatus(filter.status()))
                .and(TaskSpecifications.hasAuthorId(filter.authorId()))
                .and(TaskSpecifications.hasAssigneeId(filter.assigneeId()));

        return taskRepository.findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    @Override
    @Transactional
    public TaskResponseDto updateTask(Long taskId, TaskUpdateRequestDto request, Long requesterId, boolean isAdmin) {
        Task task = taskRepository.findWithUsersById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task with id=%d not found".formatted(taskId)));

        validateTaskAccess(task, requesterId, isAdmin);

        User assignee = request.assigneeId() == null ? null : getUserOrThrow(request.assigneeId());

        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setAssignee(assignee);

        Task updatedTask = taskRepository.save(task);
        return toTaskResponse(updatedTask);
    }

    @Override
    @Transactional
    public void deleteTask(Long taskId, Long requesterId, boolean isAdmin) {
        Task task = taskRepository.findWithUsersById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task with id=%d not found".formatted(taskId)));

        validateTaskAccess(task, requesterId, isAdmin);
        taskRepository.delete(task);
    }

    private void validateTaskAccess(Task task, Long requesterId, boolean isAdmin) {
        if (isAdmin) {
            return;
        }

        if (!task.getAuthor().getId().equals(requesterId)) {
            throw new TaskAccessDeniedException("Only task author or admin can modify this task");
        }
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User with id=%d not found".formatted(userId)));
    }

    private TaskResponseDto toTaskResponse(Task task) {
        return new TaskResponseDto(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                toUserResponse(task.getAuthor()),
                task.getAssignee() == null ? null : toUserResponse(task.getAssignee()),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }

    private UserResponseDto toUserResponse(User user) {
        return new UserResponseDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole()
        );
    }
}
