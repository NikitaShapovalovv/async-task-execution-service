package com.nikitashapovalov.asyncexecution.integration;

import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class TaskIdempotencyRepositoryTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private TaskRepository taskRepository;

    @Test
    void uniqueIdempotencyKeyConstraintWorks() {
        Instant now = Instant.now();
        taskRepository.save(new TaskEntity(UUID.randomUUID(), "t1", 1000, "id-1", 3, now));
        assertThatThrownBy(() ->
                taskRepository.saveAndFlush(new TaskEntity(UUID.randomUUID(), "t2", 1000, "id-1", 3, now))
        ).isInstanceOf(Exception.class);
    }
}
