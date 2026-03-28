package com.nikitashapovalov.asyncexecution.integration;

import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import com.nikitashapovalov.asyncexecution.service.TaskClaimService;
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
class TaskClaimServiceIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private TaskClaimService taskClaimService;

    @AfterEach
    void cleanup() {
        taskRepository.deleteAll();
    }

    @Test
    void claimNextMovesTaskToInProgressAndSetsWorkerData() {
        Instant now = Instant.now();
        TaskEntity task = taskRepository.save(new TaskEntity(
                UUID.randomUUID(), "claim-test", 1000L, "claim-key", 3, now
        ));

        var claimed = taskClaimService.claimNext("worker-A");

        assertThat(claimed).isPresent();
        assertThat(claimed.get().getId()).as("claim must target the row inserted in this test (no other NEW tasks ahead in queue)")
                .isEqualTo(task.getId());
        TaskEntity fromDb = taskRepository.findById(task.getId()).orElseThrow();
        assertThat(fromDb.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(fromDb.getWorkerId()).isEqualTo("worker-A");
        assertThat(fromDb.getStartedAt()).isNotNull();
        assertThat(fromDb.getProgressPercent()).isEqualTo(10);
    }
}
