package com.nikitashapovalov.asyncexecution.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TaskSubmitMessageDto(
        @NotBlank @Size(max = 255) String name,
        @NotNull @Positive @Max(86_400_000L) Long durationMs,
        @NotBlank @Size(max = 255) String idempotencyKey
) {
}
