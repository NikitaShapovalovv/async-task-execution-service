package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;
import com.nikitashapovalov.asyncexecution.dto.TaskSubmitMessageDto;
import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class TaskRegistrationService {
    private final TaskRepository taskRepository;
    private final TaskProcessingProperties properties;

    public TaskRegistrationService(TaskRepository taskRepository, TaskProcessingProperties properties) {
        this.taskRepository = taskRepository;
        this.properties = properties;
    }

    @Transactional
    public void register(TaskSubmitMessageDto dto) {
        if (taskRepository.findByIdempotencyKey(dto.idempotencyKey()).isPresent()) {
            return;
        }
        Instant now = Instant.now();
        TaskEntity task = new TaskEntity(
                UUID.randomUUID(),
                dto.name(),
                dto.durationMs(),
                dto.idempotencyKey(),
                properties.getMaxRetries(),
                now
        );
        try {
            taskRepository.save(task);
        } catch (DataIntegrityViolationException ex) {
            if (taskRepository.findByIdempotencyKey(dto.idempotencyKey()).isPresent()) {
                return;
            }
            throw ex;
        }
    }
}
