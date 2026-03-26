package com.nikitashapovalov.asyncexecution.kafka;

import com.nikitashapovalov.asyncexecution.dto.TaskSubmitMessageDto;
import com.nikitashapovalov.asyncexecution.service.TaskRegistrationService;
import jakarta.validation.Valid;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TaskSubmissionKafkaListener {
    private final TaskRegistrationService taskRegistrationService;

    public TaskSubmissionKafkaListener(TaskRegistrationService taskRegistrationService) {
        this.taskRegistrationService = taskRegistrationService;
    }

    @KafkaListener(
            topics = "${app.kafka.task-topic:task-submissions}",
            containerFactory = "taskKafkaListenerContainerFactory"
    )
    public void consume(@Valid TaskSubmitMessageDto message) {
        taskRegistrationService.register(message);
    }
}
