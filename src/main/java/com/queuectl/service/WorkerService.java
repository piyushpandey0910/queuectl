package com.queuectl.service;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.entity.WorkerEntity;
import com.queuectl.exception.WorkerAlreadyRunningException;
import com.queuectl.repository.JobRepository;
import com.queuectl.repository.WorkerRepository;
import com.queuectl.util.PlatformUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class WorkerService {

    private static final Logger log = LoggerFactory.getLogger(WorkerService.class);

    private final WorkerRepository workerRepo;
    private final JobRepository jobRepo;

    public WorkerService(WorkerRepository workerRepo, JobRepository jobRepo) {
        this.workerRepo = workerRepo;
        this.jobRepo = jobRepo;
    }

    @Transactional
    public void register(long pid, int count) {
        List<WorkerEntity> running = workerRepo.findByStatus("running");
        for (WorkerEntity w : running) {
            if (!PlatformUtil.isProcessAlive(w.getPid())) {
                log.info("Removing stale worker PID {}", w.getPid());
                workerRepo.delete(w);
            } else if (w.getPid() == pid) {
                throw new WorkerAlreadyRunningException("Worker already running with PID " + pid);
            }
        }
        WorkerEntity worker = new WorkerEntity(pid, count);
        worker.setStatus("running");
        workerRepo.save(worker);
        log.info("Registered worker PID {} with {} threads", pid, count);
    }

    @Transactional
    public void deregister(long pid) {
        workerRepo.findById(pid).ifPresent(w -> {
            w.setStatus("stopped");
            workerRepo.save(w);
            log.info("Deregistered worker PID {}", pid);
        });
    }

    @Transactional
    public void updateProcessedCount(long pid, int count) {
        workerRepo.findById(pid).ifPresent(w -> {
            w.setJobsProcessed(count);
            workerRepo.save(w);
        });
    }

    @Transactional(readOnly = true)
    public List<WorkerEntity> getActiveWorkers() {
        List<WorkerEntity> running = workerRepo.findByStatus("running");
        running.removeIf(w -> !PlatformUtil.isProcessAlive(w.getPid()));
        return running;
    }

    @Transactional
    public void clearStaleWorkers() {
        List<WorkerEntity> running = workerRepo.findByStatus("running");
        for (WorkerEntity w : running) {
            if (!PlatformUtil.isProcessAlive(w.getPid())) {
                log.info("Clearing stale worker PID {}", w.getPid());
                w.setStatus("stopped");
                workerRepo.save(w);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<JobEntity> getStuckJobs() {
        return jobRepo.findByState(State.PROCESSING);
    }

    @Transactional
    public void requeueStuckJobs() {
        List<JobEntity> stuck = getStuckJobs();
        for (JobEntity job : stuck) {
            job.setState(State.PENDING);
            job.setUpdatedAt(Instant.now());
            jobRepo.save(job);
            log.info("Requeued stuck job {}", job.getId());
        }
    }
}
