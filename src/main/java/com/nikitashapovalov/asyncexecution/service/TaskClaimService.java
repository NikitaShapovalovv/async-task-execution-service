package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class TaskClaimService {
    private final TaskRepository taskRepository;

    public TaskClaimService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional
    public Optional<TaskEntity> claimNext(String workerId) {
        // Core distributed-claim pattern: row lock + SKIP LOCKED in repository query.
        // This keeps claim transaction short and avoids duplicate processing
        // across service instances.
        Optional<UUID> idOpt = taskRepository.lockNextNewTaskId();
        if (idOpt.isEmpty()) {
            return Optional.empty();
        }
        TaskEntity task = taskRepository.findById(idOpt.get()).orElseThrow();
        Instant now = Instant.now();
        task.setStatus(TaskStatus.IN_PROGRESS);
        task.setStartedAt(now);
        task.setUpdatedAt(now);
        task.setWorkerId(workerId);
        task.setProgressPercent(10);
        task.setProgressMessage("Task claimed by worker");
        return Optional.of(task);
    }
}
