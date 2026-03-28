package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class TaskStateService {
    private static final Logger log = LoggerFactory.getLogger(TaskStateService.class);

    private final TaskRepository taskRepository;

    public TaskStateService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateProgress(UUID id, int progress, String message) {
        // Progress writes are isolated to avoid holding a long transaction
        // for the whole task execution time.
        log.debug("Updating progress for task {}: {}% - {}", id, progress, message);
        TaskEntity task = taskRepository.findById(id).orElseThrow();
        task.setProgressPercent(progress);
        task.setProgressMessage(message);
        task.setUpdatedAt(Instant.now());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(UUID id, String result) {
        log.info("Marking task {} as COMPLETED: {}", id, result);
        TaskEntity task = taskRepository.findById(id).orElseThrow();
        Instant now = Instant.now();
        task.setStatus(TaskStatus.COMPLETED);
        task.setResultMessage(result);
        task.setProgressPercent(100);
        task.setProgressMessage("Task completed");
        task.setFinishedAt(now);
        task.setUpdatedAt(now);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(UUID id, String error) {
        log.warn("Marking task {} as failed: {}", id, error);
        TaskEntity task = taskRepository.findById(id).orElseThrow();
        Instant now = Instant.now();
        task.setRetryCount(task.getRetryCount() + 1);
        task.setErrorMessage(error);
        task.setUpdatedAt(now);
        task.setFinishedAt(now);
        if (task.getRetryCount() >= task.getMaxRetries()) {
            // Terminal state: no more automatic retries.
            task.setStatus(TaskStatus.FINAL_FAILED);
            task.setProgressMessage("Retries exhausted");
            log.error("Task {} reached FINAL_FAILED state after {} retries", id, task.getRetryCount());
        } else {
            task.setStatus(TaskStatus.FAILED);
            task.setProgressMessage("Task failed, waiting for retry");
            log.info("Task {} marked FAILED (retry {}/{})", id, task.getRetryCount(), task.getMaxRetries());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requeueFailed(UUID id) {
        TaskEntity task = taskRepository.findById(id).orElseThrow();
        if (task.getStatus() != TaskStatus.FAILED) {
            log.debug("Skipping requeue for task {} — current status is {}", id, task.getStatus());
            return;
        }
        log.info("Requeuing failed task {} back to NEW", id);
        task.setStatus(TaskStatus.NEW);
        task.setProgressMessage("Task requeued");
        task.setUpdatedAt(Instant.now());
        task.setStartedAt(null);
        task.setFinishedAt(null);
        task.setWorkerId(null);
    }
}
