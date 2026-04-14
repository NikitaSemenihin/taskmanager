package com.nces.taskmanager.model.dto.task;

import com.nces.taskmanager.model.entity.TaskStatus;

public record TaskFilterDto(
        TaskStatus status,
        Long authorId,
        Long assigneeId
) {
}
