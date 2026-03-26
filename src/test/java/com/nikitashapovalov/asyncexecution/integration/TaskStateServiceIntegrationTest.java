package com.nikitashapovalov.asyncexecution.integration;

import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import com.nikitashapovalov.asyncexecution.service.TaskStateService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class TaskStateServiceIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskStateService taskStateService;

    @AfterEach
    void cleanup() {
        taskRepository.deleteAll();
    }

    @Test
    void failMovesTaskToFinalFailedWhenRetryBudgetExhausted() {
        Instant now = Instant.now();
        TaskEntity task = taskRepository.save(new TaskEntity(
                UUID.randomUUID(), "retry-test", 1000L, "retry-key-1", 1, now
        ));

        taskStateService.fail(task.getId(), "boom");

        TaskEntity fromDb = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(fromDb.getStatus()).isEqualTo(TaskStatus.FINAL_FAILED);
        assertThat(fromDb.getRetryCount()).isEqualTo(1);
        assertThat(fromDb.getErrorMessage()).isEqualTo("boom");
    }

    @Test
    void requeueFailedResetsRuntimeFieldsAndMovesBackToNew() {
        Instant now = Instant.now();
        TaskEntity task = taskRepository.save(new TaskEntity(
                UUID.randomUUID(), "requeue-test", 1000L, "retry-key-2", 3, now
        ));
        taskStateService.fail(task.getId(), "temporary");

        taskStateService.requeueFailed(task.getId());

        TaskEntity fromDb = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(fromDb.getStatus()).isEqualTo(TaskStatus.NEW);
        assertThat(fromDb.getStartedAt()).isNull();
        assertThat(fromDb.getFinishedAt()).isNull();
        assertThat(fromDb.getWorkerId()).isNull();
        assertThat(fromDb.getRetryCount()).isEqualTo(1);
    }
}
