package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@ConditionalOnProperty(name = "app.task.schedulers-enabled", havingValue = "true", matchIfMissing = true)
public class TaskRecoveryScheduler {
    private final TaskRepository taskRepository;
    private final TaskStateService taskStateService;
    private final TaskProcessingProperties properties;

    public TaskRecoveryScheduler(
            TaskRepository taskRepository,
            TaskStateService taskStateService,
            TaskProcessingProperties properties
    ) {
        this.taskRepository = taskRepository;
        this.taskStateService = taskStateService;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.task.recovery-delay-ms:5000}")
    @Transactional(readOnly = true)
    public void recoverStuckTasks() {
        // Crash-safe recovery: old IN_PROGRESS tasks are marked failed and requeued
        // if retry budget is not exhausted.
        Instant deadline = Instant.now().minusMillis(properties.getExecutionTimeoutMs());
        var stuckTasks = taskRepository.findByStatusAndStartedAtBefore(
                TaskStatus.IN_PROGRESS,
                deadline,
                PageRequest.of(0, 100)
        );
        for (var task : stuckTasks) {
            taskStateService.fail(task.getId(), "Execution timeout");
            taskStateService.requeueFailed(task.getId());
        }
    }

    @Scheduled(fixedDelayString = "${app.task.failed-retry-delay-ms:3000}")
    @Transactional(readOnly = true)
    public void retryFailedTasks() {
        // Separate scheduler keeps retry policy explicit and easy to tune.
        var failed = taskRepository.findAllByStatuses(java.util.List.of(TaskStatus.FAILED));
        for (var task : failed) {
            taskStateService.requeueFailed(task.getId());
        }
    }
}
