package com.queuectl.cli;

import com.queuectl.entity.ExecutionLogEntity;
import com.queuectl.service.JobService;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.List;

@Component
@Command(name = "logs", description = "Display execution logs for a job", mixinStandardHelpOptions = true)
public class LogsCommand implements Runnable {

    private final JobService jobService;

    @Parameters(paramLabel = "JOB_ID", description = "Job ID", arity = "1")
    private String jobId;

    public LogsCommand(JobService jobService) {
        this.jobService = jobService;
    }

    @Override
    public void run() {
        List<ExecutionLogEntity> logs = jobService.getLogs(jobId);
        if (logs.isEmpty()) {
            System.out.println("No logs found for job " + jobId);
            return;
        }
        System.out.println("=== Logs for " + jobId + " ===");
        for (ExecutionLogEntity log : logs) {
            System.out.printf("  [%s] %s  %s%n", log.getLevel(), log.getTimestamp(), log.getMessage());
        }
    }
}
