package com.nces.taskmanager.controller;

import com.nces.taskmanager.model.dto.task.TaskCreateRequestDto;
import com.nces.taskmanager.model.dto.task.TaskFilterDto;
import com.nces.taskmanager.model.dto.task.TaskResponseDto;
import com.nces.taskmanager.model.dto.task.TaskUpdateRequestDto;
import com.nces.taskmanager.security.AuthenticatedUser;
import com.nces.taskmanager.service.TaskService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponseDto createTask(@Valid @RequestBody TaskCreateRequestDto request,
                                      @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return taskService.createTask(request, currentUser.getId());
    }

    @GetMapping("/{id}")
    public TaskResponseDto getTaskById(@PathVariable Long id) {
        return taskService.getTaskById(id);
    }

    @GetMapping
    public List<TaskResponseDto> getTasks(@RequestParam(required = false) com.nces.taskmanager.model.entity.TaskStatus status,
                                          @RequestParam(required = false) Long authorId,
                                          @RequestParam(required = false) Long assigneeId) {
        return taskService.getTasks(new TaskFilterDto(status, authorId, assigneeId));
    }

    @PutMapping("/{id}")
    public TaskResponseDto updateTask(@PathVariable Long id,
                                      @Valid @RequestBody TaskUpdateRequestDto request,
                                      @AuthenticationPrincipal AuthenticatedUser currentUser) {
        return taskService.updateTask(id, request, currentUser.getId(), currentUser.isAdmin());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long id,
                           @AuthenticationPrincipal AuthenticatedUser currentUser) {
        taskService.deleteTask(id, currentUser.getId(), currentUser.isAdmin());
    }
}
