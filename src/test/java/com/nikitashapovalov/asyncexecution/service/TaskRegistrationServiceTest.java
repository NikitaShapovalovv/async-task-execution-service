package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;
import com.nikitashapovalov.asyncexecution.dto.TaskSubmitMessageDto;
import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import com.nikitashapovalov.asyncexecution.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskRegistrationServiceTest {
    @Mock
    private TaskRepository taskRepository;

    @Test
    void createsTaskWhenIdempotencyKeyIsNew() {
        TaskProcessingProperties props = new TaskProcessingProperties();
        TaskRegistrationService service = new TaskRegistrationService(taskRepository, props);
        when(taskRepository.findByIdempotencyKey("k-1")).thenReturn(Optional.empty());

        service.register(new TaskSubmitMessageDto("report", 1000L, "k-1"));

        ArgumentCaptor<TaskEntity> captor = ArgumentCaptor.forClass(TaskEntity.class);
        verify(taskRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("report");
    }

    @Test
    void skipsDuplicateByIdempotencyKey() {
        TaskProcessingProperties props = new TaskProcessingProperties();
        TaskRegistrationService service = new TaskRegistrationService(taskRepository, props);
        when(taskRepository.findByIdempotencyKey("k-1"))
                .thenReturn(Optional.of(org.mockito.Mockito.mock(TaskEntity.class)));

        service.register(new TaskSubmitMessageDto("report", 1000L, "k-1"));

        verify(taskRepository, never()).save(org.mockito.Mockito.any());
    }
}
