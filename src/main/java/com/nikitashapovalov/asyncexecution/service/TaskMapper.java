package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.dto.TaskResponseDto;
import com.nikitashapovalov.asyncexecution.entity.TaskEntity;

public final class TaskMapper {
    private TaskMapper() {
    }

    public static TaskResponseDto toResponse(TaskEntity task) {
        return new TaskResponseDto(
                task.getId(),
                task.getName(),
                task.getDurationMs(),
                task.getStatus(),
                task.getProgressPercent(),
                task.getProgressMessage(),
                task.getResultMessage(),
                task.getErrorMessage(),
                task.getRetryCount(),
                task.getMaxRetries(),
                task.getWorkerId(),
                task.getCreatedAt(),
                task.getStartedAt(),
                task.getFinishedAt(),
                task.getUpdatedAt()
        );
    }
}
