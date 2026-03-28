package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;
import com.nikitashapovalov.asyncexecution.entity.TaskEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class TaskExecutionService {
    private static final Logger log = LoggerFactory.getLogger(TaskExecutionService.class);

    private final TaskProcessingProperties properties;
    private final TaskStateService taskStateService;

    public TaskExecutionService(TaskProcessingProperties properties, TaskStateService taskStateService) {
        this.properties = properties;
        this.taskStateService = taskStateService;
    }

    public void execute(TaskEntity task) {
        long interval = Math.max(200, properties.getProgressUpdateIntervalMs());
        long duration = task.getDurationMs();
        log.info("Starting execution of task {} (duration={}ms, progressInterval={}ms)", task.getId(), duration, interval);
        try {
            long elapsed = 0;
            while (elapsed < duration) {
                long step = Math.min(interval, duration - elapsed);
                Thread.sleep(step);
                elapsed += step;
                int progress = (int) Math.min(99, (elapsed * 100) / duration);
                log.debug("Task {} progress: {}% (elapsed={}ms/{}ms)", task.getId(), progress, elapsed, duration);
                taskStateService.updateProgress(task.getId(), progress, "Task in progress");
            }
            log.info("Task {} completed successfully", task.getId());
            taskStateService.complete(task.getId(), "Completed successfully");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Task {} was interrupted", task.getId());
            taskStateService.fail(task.getId(), "Task interrupted");
        } catch (Exception e) {
            String message = e.getMessage() == null ? "Execution error" : e.getMessage();
            log.error("Task {} failed: {}", task.getId(), message, e);
            taskStateService.fail(task.getId(), message);
        }
    }
}
