package com.queuectl.scheduler;

import com.queuectl.service.WorkerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class StaleJobScheduler {

    private static final Logger log = LoggerFactory.getLogger(StaleJobScheduler.class);

    private final WorkerService workerService;

    public StaleJobScheduler(WorkerService workerService) {
        this.workerService = workerService;
    }

    @Scheduled(fixedDelay = 60000)
    public void requeueStuckJobs() {
        try {
            int stuck = workerService.getStuckJobs().size();
            if (stuck > 0) {
                log.info("Found {} stuck jobs, requeuing...", stuck);
                workerService.requeueStuckJobs();
            }
        } catch (Exception e) {
            log.debug("Scheduler skipped cycle: {}", e.getMessage());
        }
    }
}
