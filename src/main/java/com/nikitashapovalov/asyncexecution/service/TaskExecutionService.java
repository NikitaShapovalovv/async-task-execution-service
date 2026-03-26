package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;
import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import org.springframework.stereotype.Service;

@Service
public class TaskExecutionService {
    private final TaskProcessingProperties properties;
    private final TaskStateService taskStateService;

    public TaskExecutionService(TaskProcessingProperties properties, TaskStateService taskStateService) {
        this.properties = properties;
        this.taskStateService = taskStateService;
    }

    public void execute(TaskEntity task) {
        long interval = Math.max(200, properties.getProgressUpdateIntervalMs());
        long duration = task.getDurationMs();
        try {
            long elapsed = 0;
            while (elapsed < duration) {
                long step = Math.min(interval, duration - elapsed);
                Thread.sleep(step);
                elapsed += step;
                int progress = (int) Math.min(99, (elapsed * 100) / duration);
                taskStateService.updateProgress(task.getId(), progress, "Task in progress");
            }
            taskStateService.complete(task.getId(), "Completed successfully");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            taskStateService.fail(task.getId(), "Task interrupted");
        } catch (Exception e) {
            String message = e.getMessage() == null ? "Execution error" : e.getMessage();
            taskStateService.fail(task.getId(), message);
        }
    }
}
