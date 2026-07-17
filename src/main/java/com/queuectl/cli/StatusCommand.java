package com.queuectl.cli;

import com.queuectl.entity.JobEntity.State;
import com.queuectl.entity.WorkerEntity;
import com.queuectl.service.JobService;
import com.queuectl.service.MetricsService;
import com.queuectl.service.WorkerService;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;

import java.util.List;
import java.util.Map;

@Component
@Command(name = "status", description = "Show queue and worker status", mixinStandardHelpOptions = true)
public class StatusCommand implements Runnable {

    private final JobService jobService;
    private final WorkerService workerService;
    private final MetricsService metricsService;

    public StatusCommand(JobService jobService, WorkerService workerService, MetricsService metricsService) {
        this.jobService = jobService;
        this.workerService = workerService;
        this.metricsService = metricsService;
    }

    @Override
    public void run() {
        workerService.clearStaleWorkers();
        Map<String, Object> m = metricsService.computeMetrics();

        System.out.println("=== QueueCTL Status ===");
        System.out.printf("  pending    : %d%n", m.get("pending"));
        System.out.printf("  processing : %d%n", m.get("processing"));
        System.out.printf("  completed  : %d%n", m.get("completed"));
        System.out.printf("  failed     : %d%n", m.get("failed"));
        System.out.printf("  dead       : %d%n", m.get("dead"));
        System.out.println("  ------------------------");
        System.out.printf("  total      : %d%n", m.get("total"));

        if (m.containsKey("avgExecutionTimeMs")) {
            System.out.printf("  avg exec   : %sms%n", m.get("avgExecutionTimeMs"));
        }
        if (m.containsKey("successRate")) {
            System.out.printf("  success    : %s%n", m.get("successRate"));
        }
        if (m.containsKey("failureRate")) {
            System.out.printf("  failure    : %s%n", m.get("failureRate"));
        }

        List<WorkerEntity> workers = workerService.getActiveWorkers();
        System.out.println("  ------------------------");
        System.out.printf("  active workers: %d%n", workers.size());
        for (WorkerEntity w : workers) {
            System.out.printf("    pid=%d  threads=%d  processed=%d%n",
                    w.getPid(), w.getCount(), w.getJobsProcessed());
        }
    }
}
