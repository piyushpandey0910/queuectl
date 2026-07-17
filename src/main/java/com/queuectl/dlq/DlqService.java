package com.queuectl.dlq;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.exception.JobNotFoundException;
import com.queuectl.logging.JobLogger;
import com.queuectl.repository.JobRepository;
import com.queuectl.service.JobService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class DlqService {

    private static final Logger log = LoggerFactory.getLogger(DlqService.class);

    private final JobRepository jobRepo;
    private final JobService jobService;
    private final JobLogger jobLogger;

    public DlqService(JobRepository jobRepo, JobService jobService, JobLogger jobLogger) {
        this.jobRepo = jobRepo;
        this.jobService = jobService;
        this.jobLogger = jobLogger;
    }

    @Transactional(readOnly = true)
    public List<JobEntity> listDeadJobs() {
        return jobRepo.findByStateOrdered(State.DEAD);
    }

    @Transactional
    public void retryJob(String jobId) {
        JobEntity job = jobRepo.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));

        if (job.getState() != State.DEAD) {
            throw new IllegalStateException("Job " + jobId + " is not in DEAD state (current: " + job.getState() + ")");
        }

        jobService.resetForRetry(job);
        log.info("DLQ job {} reset for retry", jobId);
    }

    @Transactional
    public int purge() {
        List<JobEntity> dead = jobRepo.findByStateOrdered(State.DEAD);
        for (JobEntity job : dead) {
            jobRepo.delete(job);
            jobLogger.log(job.getId(), "INFO", "Job purged from DLQ");
        }
        log.info("Purged {} dead jobs", dead.size());
        return dead.size();
    }
}
