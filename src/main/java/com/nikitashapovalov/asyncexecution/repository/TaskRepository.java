package com.nikitashapovalov.asyncexecution.repository;

import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.enums.TaskStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<TaskEntity, UUID> {
    Optional<TaskEntity> findByIdempotencyKey(String idempotencyKey);

    @Query(value = """
            SELECT id
            FROM tasks
            WHERE status = 'NEW'
            ORDER BY created_at
            LIMIT 1
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<UUID> lockNextNewTaskId();

    List<TaskEntity> findByStatusAndStartedAtBefore(TaskStatus status, Instant startedAtBefore, Pageable pageable);

    long countByStatus(TaskStatus status);

    @Query("select t from TaskEntity t where t.status in :statuses")
    List<TaskEntity> findAllByStatuses(@Param("statuses") List<TaskStatus> statuses);
}
