package com.queuectl.service;

import com.queuectl.entity.ExecutionLogEntity;
import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.exception.InvalidCommandException;
import com.queuectl.exception.JobNotFoundException;
import com.queuectl.logging.JobLogger;
import com.queuectl.repository.ExecutionLogRepository;
import com.queuectl.repository.JobRepository;
import com.queuectl.util.IdGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    private final JobRepository jobRepo;
    private final ExecutionLogRepository logRepo;
    private final IdGenerator idGenerator;
    private final JobLogger jobLogger;

    public JobService(JobRepository jobRepo, ExecutionLogRepository logRepo,
                       IdGenerator idGenerator, JobLogger jobLogger) {
        this.jobRepo = jobRepo;
        this.logRepo = logRepo;
        this.idGenerator = idGenerator;
        this.jobLogger = jobLogger;
    }

    @Transactional
    public JobEntity enqueue(String command, int maxRetries) {
        validateCommand(command);
        String id = idGenerator.generate();
        JobEntity job = new JobEntity(id, command, maxRetries);
        jobRepo.save(job);
        jobLogger.log(job.getId(), "INFO", "Job enqueued: '" + command + "'");
        log.info("Enqueued job {} : {}", id, command);
        return job;
    }

    private void validateCommand(String command) {
        if (command == null || command.isBlank()) {
            throw new InvalidCommandException("Command cannot be empty");
        }
    }

    @Transactional(readOnly = true)
    public JobEntity getById(String id) {
        return jobRepo.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<JobEntity> listByState(String stateStr) {
        if (stateStr == null || stateStr.isBlank()) {
            return jobRepo.findAllOrdered();
        }
        State state = parseState(stateStr);
        return jobRepo.findByStateOrdered(state);
    }

    @Transactional(readOnly = true)
    public long countByState(State state) {
        return jobRepo.countByState(state);
    }

    @Transactional
    public JobEntity save(JobEntity job) {
        job.setUpdatedAt(Instant.now());
        return jobRepo.save(job);
    }

    @Transactional
    public Optional<JobEntity> claimNextJob() {
        long now = System.currentTimeMillis();
        List<State> claimable = List.of(State.PENDING, State.FAILED);
        Optional<JobEntity> jobOpt = jobRepo.findClaimableJob(claimable, now);
        if (jobOpt.isPresent()) {
            JobEntity job = jobOpt.get();
            job.setState(State.PROCESSING);
            job.setUpdatedAt(Instant.now());
            jobRepo.save(job);
            log.info("Claimed job {}", job.getId());
        }
        return jobOpt;
    }

    @Transactional
    public void markCompleted(JobEntity job, int exitCode, String stdout, String stderr, long durationMs) {
        job.setState(State.COMPLETED);
        job.setExitCode(exitCode);
        job.setStdout(stdout);
        job.setStderr(stderr);
        job.setDurationMs(durationMs);
        job.setLastError(null);
        save(job);
        jobLogger.log(job.getId(), "INFO",
                String.format("Job completed: exit=%d, duration=%dms", exitCode, durationMs));
        log.info("Job {} completed (exit={}, duration={}ms)", job.getId(), exitCode, durationMs);
    }

    @Transactional
    public void markFailed(JobEntity job, String error, int exitCode, String stdout, String stderr, long durationMs) {
        job.setAttempts(job.getAttempts() + 1);
        job.setLastError(error);
        job.setExitCode(exitCode);
        job.setStdout(stdout);
        job.setStderr(stderr);
        job.setDurationMs(durationMs);
        save(job);
        jobLogger.log(job.getId(), "WARN",
                String.format("Job failed: exit=%d, error=%s, attempt=%d/%d",
                        exitCode, error, job.getAttempts(), job.getMaxRetries()));
        log.warn("Job {} failed (exit={}, attempt={}/{})", job.getId(), exitCode,
                job.getAttempts(), job.getMaxRetries());
    }

    @Transactional
    public void markDead(JobEntity job, String error) {
        job.setState(State.DEAD);
        job.setLastError(error);
        job.setNextRunAt(0);
        save(job);
        jobLogger.log(job.getId(), "ERROR",
                String.format("Job moved to DLQ after %d attempts: %s", job.getAttempts(), error));
        log.error("Job {} -> DEAD LETTER (attempts={})", job.getId(), job.getAttempts());
    }

    @Transactional
    public void scheduleRetry(JobEntity job, long backoffMs) {
        job.setState(State.FAILED);
        job.setNextRunAt(System.currentTimeMillis() + backoffMs);
        save(job);
        jobLogger.log(job.getId(), "INFO",
                String.format("Retry scheduled in %dms (attempt %d/%d)",
                        backoffMs, job.getAttempts(), job.getMaxRetries()));
        log.info("Job {} retry scheduled in {}ms", job.getId(), backoffMs);
    }

    @Transactional
    public void resetForRetry(JobEntity job) {
        job.setAttempts(0);
        job.setState(State.PENDING);
        job.setNextRunAt(0);
        job.setLastError(null);
        job.setExitCode(null);
        job.setStdout(null);
        job.setStderr(null);
        save(job);
        jobLogger.log(job.getId(), "INFO", "Job reset for retry from DLQ");
        log.info("Job {} reset for retry from DLQ", job.getId());
    }

    @Transactional(readOnly = true)
    public List<ExecutionLogEntity> getLogs(String jobId) {
        return logRepo.findByJobIdOrderByTimestampAsc(jobId);
    }

    private State parseState(String stateStr) {
        try {
            return State.valueOf(stateStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidCommandException(
                    "Invalid state: '" + stateStr + "'. Valid: PENDING, PROCESSING, COMPLETED, FAILED, DEAD");
        }
    }
}
