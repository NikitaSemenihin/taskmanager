package com.nces.taskmanager.model.dto.task;

import com.nces.taskmanager.model.dto.user.UserResponseDto;
import com.nces.taskmanager.model.entity.TaskPriority;
import com.nces.taskmanager.model.entity.TaskStatus;

import java.time.LocalDateTime;

public record TaskResponseDto(
        Long id,
        String title,
        String description,
        TaskStatus status,
        TaskPriority priority,
        UserResponseDto author,
        UserResponseDto assignee,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
