package com.nikitashapovalov.asyncexecution.worker;

import com.nikitashapovalov.asyncexecution.config.TaskProcessingProperties;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Component
public class TaskWorkerExecutor {
    private static final Logger log = LoggerFactory.getLogger(TaskWorkerExecutor.class);

    private final ThreadPoolExecutor executor;

    public TaskWorkerExecutor(TaskProcessingProperties properties) {
        int poolSize = Math.max(1, properties.getWorkerPoolSize());
        int queueCapacity = Math.max(1, properties.getWorkerQueueCapacity());
        BlockingQueue<Runnable> queue = new ArrayBlockingQueue<>(queueCapacity);
        this.executor = new ThreadPoolExecutor(poolSize, poolSize, 0L, TimeUnit.MILLISECONDS, queue);
        log.info("TaskWorkerExecutor created: poolSize={}, queueCapacity={}", poolSize, queueCapacity);
    }

    public int availableSlots() {
        // Capacity = free worker threads + free queue cells.
        return Math.max(0, executor.getMaximumPoolSize() + executor.getQueue().remainingCapacity() - executor.getActiveCount());
    }

    public void submit(Runnable task) {
        log.debug("Submitting task to executor (active={}, queued={})", executor.getActiveCount(), executor.getQueue().size());
        executor.execute(task);
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down TaskWorkerExecutor (active={}, queued={})", executor.getActiveCount(), executor.getQueue().size());
        executor.shutdownNow();
    }
}
