package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.worker.TaskWorkerExecutor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.task.schedulers-enabled", havingValue = "true", matchIfMissing = true)
public class TaskDispatchScheduler {
    private final TaskClaimService taskClaimService;
    private final TaskExecutionService taskExecutionService;
    private final TaskWorkerExecutor workerExecutor;
    private final String instanceId;

    public TaskDispatchScheduler(
            TaskClaimService taskClaimService,
            TaskExecutionService taskExecutionService,
            TaskWorkerExecutor workerExecutor
    ) {
        this.taskClaimService = taskClaimService;
        this.taskExecutionService = taskExecutionService;
        this.workerExecutor = workerExecutor;
        this.instanceId = resolveHost() + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Scheduled(fixedDelayString = "${app.task.dispatch-delay-ms:300}")
    public void dispatch() {
        int available = workerExecutor.availableSlots();
        for (int i = 0; i < available; i++) {
            var taskOpt = taskClaimService.claimNext(instanceId);
            if (taskOpt.isEmpty()) {
                return;
            }
            workerExecutor.submit(() -> taskExecutionService.execute(taskOpt.get()));
        }
    }

    private String resolveHost() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "unknown-host";
        }
    }
}
