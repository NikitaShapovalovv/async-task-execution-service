package com.nikitashapovalov.asyncexecution.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.task")
public class TaskProcessingProperties {
    private int workerPoolSize = 4;
    private int workerQueueCapacity = 100;
    private long dispatchDelayMs = 300;
    private long progressUpdateIntervalMs = 1000;
    private int maxRetries = 3;
    private long executionTimeoutMs = 60_000;

    public int getWorkerPoolSize() {
        return workerPoolSize;
    }

    public void setWorkerPoolSize(int workerPoolSize) {
        this.workerPoolSize = workerPoolSize;
    }

    public int getWorkerQueueCapacity() {
        return workerQueueCapacity;
    }

    public void setWorkerQueueCapacity(int workerQueueCapacity) {
        this.workerQueueCapacity = workerQueueCapacity;
    }

    public long getDispatchDelayMs() {
        return dispatchDelayMs;
    }

    public void setDispatchDelayMs(long dispatchDelayMs) {
        this.dispatchDelayMs = dispatchDelayMs;
    }

    public long getProgressUpdateIntervalMs() {
        return progressUpdateIntervalMs;
    }

    public void setProgressUpdateIntervalMs(long progressUpdateIntervalMs) {
        this.progressUpdateIntervalMs = progressUpdateIntervalMs;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public long getExecutionTimeoutMs() {
        return executionTimeoutMs;
    }

    public void setExecutionTimeoutMs(long executionTimeoutMs) {
        this.executionTimeoutMs = executionTimeoutMs;
    }
}
