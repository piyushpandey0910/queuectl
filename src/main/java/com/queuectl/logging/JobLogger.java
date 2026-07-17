package com.queuectl.logging;

import com.queuectl.entity.ExecutionLogEntity;
import com.queuectl.repository.ExecutionLogRepository;
import org.springframework.stereotype.Component;

@Component
public class JobLogger {

    private final ExecutionLogRepository repo;

    public JobLogger(ExecutionLogRepository repo) {
        this.repo = repo;
    }

    public void log(String jobId, String level, String message) {
        ExecutionLogEntity entry = new ExecutionLogEntity(jobId, level, message);
        repo.save(entry);
    }
}
