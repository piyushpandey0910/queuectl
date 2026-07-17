package com.queuectl.cli;

import com.queuectl.entity.JobEntity;
import com.queuectl.service.JobService;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

@Component
@Command(name = "inspect", description = "Inspect a single job", mixinStandardHelpOptions = true)
public class InspectCommand implements Runnable {

    private final JobService jobService;

    @Parameters(paramLabel = "JOB_ID", description = "Job ID to inspect", arity = "1")
    private String jobId;

    public InspectCommand(JobService jobService) {
        this.jobService = jobService;
    }

    @Override
    public void run() {
        JobEntity j = jobService.getById(jobId);
        System.out.println("=== Job " + j.getId() + " ===");
        System.out.println("  command    : " + j.getCommand());
        System.out.println("  state      : " + j.getState());
        System.out.println("  attempts   : " + j.getAttempts() + " / " + j.getMaxRetries());
        System.out.println("  created    : " + j.getCreatedAt());
        System.out.println("  updated    : " + j.getUpdatedAt());
        System.out.println("  next_run   : " + (j.getNextRunAt() > 0
                ? java.time.Instant.ofEpochMilli(j.getNextRunAt()).toString() : "immediate"));
        System.out.println("  exit_code  : " + (j.getExitCode() != null ? j.getExitCode() : "n/a"));
        System.out.println("  duration   : " + (j.getDurationMs() != null ? j.getDurationMs() + "ms" : "n/a"));
        System.out.println("  worker_pid : " + (j.getWorkerPid() != null ? j.getWorkerPid() : "n/a"));
        System.out.println("  last_error : " + (j.getLastError() != null ? j.getLastError() : "none"));
        if (j.getStdout() != null && !j.getStdout().isBlank()) {
            System.out.println("  stdout     : " + truncate(j.getStdout(), 200));
        }
        if (j.getStderr() != null && !j.getStderr().isBlank()) {
            System.out.println("  stderr     : " + truncate(j.getStderr(), 200));
        }
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }
}
