package com.nikitashapovalov.asyncexecution.dto;

import java.time.Instant;

public record ApiErrorDto(
        String code,
        String message,
        Instant timestamp,
        String path
) {
}
