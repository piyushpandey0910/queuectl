package com.queuectl.service;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.entity.WorkerEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MetricsService {

    private final JobService jobService;
    private final WorkerService workerService;

    public MetricsService(JobService jobService, WorkerService workerService) {
        this.jobService = jobService;
        this.workerService = workerService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> computeMetrics() {
        Map<String, Object> m = new HashMap<>();

        long pending    = jobService.countByState(State.PENDING);
        long processing = jobService.countByState(State.PROCESSING);
        long completed  = jobService.countByState(State.COMPLETED);
        long failed     = jobService.countByState(State.FAILED);
        long dead       = jobService.countByState(State.DEAD);
        long total      = pending + processing + completed + failed + dead;

        m.put("pending", pending);
        m.put("processing", processing);
        m.put("completed", completed);
        m.put("failed", failed);
        m.put("dead", dead);
        m.put("total", total);

        List<JobEntity> completedJobs = jobService.listByState("COMPLETED");
        if (!completedJobs.isEmpty()) {
            double avgDuration = completedJobs.stream()
                    .filter(j -> j.getDurationMs() != null)
                    .mapToLong(JobEntity::getDurationMs)
                    .average()
                    .orElse(0);
            m.put("avgExecutionTimeMs", Math.round(avgDuration));
        }

        if (total > 0) {
            double successRate = (completed * 100.0) / total;
            double failureRate = ((failed + dead) * 100.0) / total;
            m.put("successRate", String.format("%.1f%%", successRate));
            m.put("failureRate", String.format("%.1f%%", failureRate));
        }

        List<WorkerEntity> workers = workerService.getActiveWorkers();
        m.put("activeWorkers", workers.size());
        int totalThreads = workers.stream().mapToInt(WorkerEntity::getCount).sum();
        m.put("totalWorkerThreads", totalThreads);

        return m;
    }
}
