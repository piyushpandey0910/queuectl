package com.queuectl.worker;

import com.queuectl.config.ConfigService;
import com.queuectl.config.QueueCtlProperties;
import com.queuectl.entity.JobEntity;
import com.queuectl.execution.CommandExecutionService;
import com.queuectl.execution.CommandExecutionService.ExecutionResult;
import com.queuectl.logging.JobLogger;
import com.queuectl.retry.RetryService;
import com.queuectl.service.JobService;
import com.queuectl.service.WorkerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class WorkerManager {

    private static final Logger log = LoggerFactory.getLogger(WorkerManager.class);

    private final JobService jobService;
    private final WorkerService workerService;
    private final CommandExecutionService execService;
    private final RetryService retryService;
    private final ConfigService configService;
    private final JobLogger jobLogger;
    private final QueueCtlProperties properties;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger processed = new AtomicInteger();
    private final CountDownLatch shutdownLatch = new CountDownLatch(1);
    private ExecutorService pool;
    private long workerPid;

    public WorkerManager(JobService jobService, WorkerService workerService,
                         CommandExecutionService execService, RetryService retryService,
                         ConfigService configService, JobLogger jobLogger,
                         QueueCtlProperties properties) {
        this.jobService = jobService;
        this.workerService = workerService;
        this.execService = execService;
        this.retryService = retryService;
        this.configService = configService;
        this.jobLogger = jobLogger;
        this.properties = properties;
    }

    public void start(int concurrency) {
        running.set(true);
        workerPid = ProcessHandle.current().pid();
        pool = Executors.newFixedThreadPool(concurrency);

        workerService.register(workerPid, concurrency);
        log.info("Worker started: PID={}, threads={}", workerPid, concurrency);

        Runtime.getRuntime().addShutdownHook(new Thread(this::gracefulShutdown));

        for (int i = 0; i < concurrency; i++) {
            pool.submit(this::workerLoop);
        }

        try {
            shutdownLatch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void gracefulShutdown() {
        if (!running.compareAndSet(true, false)) return;
        log.info("Graceful shutdown initiated...");
        running.set(false);
        pool.shutdown();
        try {
            int timeout = properties.getGracefulShutdownTimeoutS();
            if (!pool.awaitTermination(timeout, TimeUnit.SECONDS)) {
                log.warn("Forcing shutdown after {}s", timeout);
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        try {
            workerService.deregister(workerPid);
        } catch (Exception e) {
            log.warn("Could not deregister worker: {}", e.getMessage());
        }
        log.info("Worker stopped. Processed={} jobs", processed.get());
        shutdownLatch.countDown();
    }

    private void workerLoop() {
        while (running.get()) {
            try {
                var jobOpt = jobService.claimNextJob();
                if (jobOpt.isEmpty()) {
                    Thread.sleep(properties.getPollIntervalMs());
                    continue;
                }
                executeJob(jobOpt.get());
                processed.incrementAndGet();
                try {
                    workerService.updateProcessedCount(workerPid, processed.get());
                } catch (Exception ignored) {}
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (org.springframework.dao.PessimisticLockingFailureException e) {
                try { Thread.sleep(100); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
            } catch (Exception e) {
                log.error("Worker loop error: {}", e.getMessage());
                try { Thread.sleep(200); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
            }
        }
    }

    private void executeJob(JobEntity job) {
        log.info("Executing job {} (attempt {}/{})", job.getId(), job.getAttempts() + 1, job.getMaxRetries());
        jobLogger.log(job.getId(), "INFO",
                String.format("Job started: attempt %d/%d", job.getAttempts() + 1, job.getMaxRetries()));

        int timeout = configService.getTimeoutSeconds();
        ExecutionResult result = execService.execute(job.getCommand(), timeout);

        if (result.timedOut()) {
            handleFailure(job, "Execution timed out after " + timeout + "s", -1, result.stdout(), result.stderr(), result.durationMs());
            return;
        }

        if (result.exitCode() == 0) {
            jobService.markCompleted(job, result.exitCode(), result.stdout(), result.stderr(), result.durationMs());
        } else {
            handleFailure(job, "exit code " + result.exitCode(), result.exitCode(),
                    result.stdout(), result.stderr(), result.durationMs());
        }
    }

    private void handleFailure(JobEntity job, String error, int exitCode, String stdout, String stderr, long durationMs) {
        jobService.markFailed(job, error, exitCode, stdout, stderr, durationMs);

        int maxRetries = job.getMaxRetries();
        if (!retryService.shouldRetry(job.getAttempts(), maxRetries)) {
            jobService.markDead(job, error);
        } else {
            long backoff = retryService.computeBackoffMs(job.getAttempts());
            jobService.scheduleRetry(job, backoff);
        }
    }
}
