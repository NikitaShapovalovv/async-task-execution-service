package com.nikitashapovalov.asyncexecution.integration;

import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;
import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import com.nikitashapovalov.asyncexecution.service.TaskRecoveryScheduler;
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
class TaskRecoverySchedulerIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskStateService taskStateService;

    @AfterEach
    void cleanup() {
        taskRepository.deleteAll();
    }

    @Test
    void recoverStuckTasksRequeuesOldInProgressTask() {
        Instant now = Instant.now();
        TaskEntity task = new TaskEntity(UUID.randomUUID(), "stuck", 1000L, "stuck-key", 3, now);
        task.setStatus(TaskStatus.IN_PROGRESS);
        task.setStartedAt(now.minusSeconds(3600));
        task.setUpdatedAt(now.minusSeconds(3600));
        taskRepository.save(task);

        TaskProcessingProperties properties = new TaskProcessingProperties();
        properties.setExecutionTimeoutMs(10L);
        TaskRecoveryScheduler recoveryScheduler = new TaskRecoveryScheduler(taskRepository, taskStateService, properties);
        recoveryScheduler.recoverStuckTasks();

        TaskEntity fromDb = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(fromDb.getStatus()).isEqualTo(TaskStatus.NEW);
        assertThat(fromDb.getRetryCount()).isEqualTo(1);
        assertThat(fromDb.getProgressMessage()).isEqualTo("Task requeued");
    }
}
