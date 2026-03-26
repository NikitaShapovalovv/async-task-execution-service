package com.nikitashapovalov.asyncexecution.dto;

import com.nikitashapovalov.asyncexecution.enums.TaskStatus;

import java.time.Instant;
import java.util.UUID;

public record TaskResponseDto(
        UUID id,
        String name,
        long durationMs,
        TaskStatus status,
        int progressPercent,
        String progressMessage,
        String resultMessage,
        String errorMessage,
        int retryCount,
        int maxRetries,
        String workerId,
        Instant createdAt,
        Instant startedAt,
        Instant finishedAt,
        Instant updatedAt
) {
}
