package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.dto.TaskResponseDto;
import com.nikitashapovalov.asyncexecution.exception.TaskNotFoundException;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class TaskQueryService {
    private final TaskRepository taskRepository;

    public TaskQueryService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Transactional(readOnly = true)
    public TaskResponseDto getById(UUID id) {
        return taskRepository.findById(id)
                .map(TaskMapper::toResponse)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }
}
