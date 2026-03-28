package com.nikitashapovalov.asyncexecution.service;

import com.nikitashapovalov.asyncexecution.worker.TaskWorkerExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.task.schedulers-enabled", havingValue = "true", matchIfMissing = true)
public class TaskDispatchScheduler {
    private static final Logger log = LoggerFactory.getLogger(TaskDispatchScheduler.class);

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
        log.info("TaskDispatchScheduler initialized with instanceId={}", instanceId);
    }

    @Scheduled(fixedDelayString = "${app.task.dispatch-delay-ms:300}")
    public void dispatch() {
        int available = workerExecutor.availableSlots();
        if (available > 0) {
            log.debug("Dispatch cycle: {} available slot(s)", available);
        }
        for (int i = 0; i < available; i++) {
            var taskOpt = taskClaimService.claimNext(instanceId);
            if (taskOpt.isEmpty()) {
                log.debug("No more tasks to claim, ending dispatch cycle");
                return;
            }
            log.info("Dispatching task {} to worker pool", taskOpt.get().getId());
            workerExecutor.submit(() -> taskExecutionService.execute(taskOpt.get()));
        }
    }

    private String resolveHost() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            log.warn("Could not resolve hostname, using fallback", e);
            return "unknown-host";
        }
    }
}
