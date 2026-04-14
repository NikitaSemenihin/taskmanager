package com.nces.taskmanager.service;

import com.nces.taskmanager.model.dto.task.TaskCreateRequestDto;
import com.nces.taskmanager.model.dto.task.TaskFilterDto;
import com.nces.taskmanager.model.dto.task.TaskResponseDto;
import com.nces.taskmanager.model.dto.task.TaskUpdateRequestDto;

import java.util.List;

public interface TaskService {

    TaskResponseDto createTask(TaskCreateRequestDto request, Long authorId);

    TaskResponseDto getTaskById(Long taskId);

    List<TaskResponseDto> getTasks(TaskFilterDto filter);

    TaskResponseDto updateTask(Long taskId, TaskUpdateRequestDto request, Long requesterId, boolean isAdmin);

    void deleteTask(Long taskId, Long requesterId, boolean isAdmin);
}
