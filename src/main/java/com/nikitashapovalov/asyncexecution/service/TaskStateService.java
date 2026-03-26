package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class TaskStateService {
    private final TaskRepository taskRepository;

    public TaskStateService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateProgress(UUID id, int progress, String message) {
        // Progress writes are isolated to avoid holding a long transaction
        // for the whole task execution time.
        TaskEntity task = taskRepository.findById(id).orElseThrow();
        task.setProgressPercent(progress);
        task.setProgressMessage(message);
        task.setUpdatedAt(Instant.now());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(UUID id, String result) {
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
        } else {
            task.setStatus(TaskStatus.FAILED);
            task.setProgressMessage("Task failed, waiting for retry");
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void requeueFailed(UUID id) {
        TaskEntity task = taskRepository.findById(id).orElseThrow();
        if (task.getStatus() != TaskStatus.FAILED) {
            return;
        }
        task.setStatus(TaskStatus.NEW);
        task.setProgressMessage("Task requeued");
        task.setUpdatedAt(Instant.now());
        task.setStartedAt(null);
        task.setFinishedAt(null);
        task.setWorkerId(null);
    }
}
