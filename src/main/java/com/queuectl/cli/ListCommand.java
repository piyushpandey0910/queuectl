package com.queuectl.cli;

import com.queuectl.entity.JobEntity;
import com.queuectl.service.JobService;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.List;

@Component
@Command(name = "list", description = "List jobs, optionally filtered by state", mixinStandardHelpOptions = true)
public class ListCommand implements Runnable {

    private final JobService jobService;

    @Parameters(paramLabel = "STATE", arity = "0..1",
            description = "Filter by state: pending|processing|completed|failed|dead")
    private String state;

    public ListCommand(JobService jobService) {
        this.jobService = jobService;
    }

    @Override
    public void run() {
        List<JobEntity> jobs = jobService.listByState(state);
        if (jobs.isEmpty()) {
            System.out.println("No jobs found" + (state != null ? " in state '" + state + "'" : "") + ".");
            return;
        }
        System.out.printf("%-38s  %-10s  %-8s  %-8s  %-20s  %s%n",
                "ID", "STATE", "ATTEMPTS", "EXIT", "UPDATED", "COMMAND");
        for (JobEntity j : jobs) {
            String updated = j.getUpdatedAt() != null
                    ? j.getUpdatedAt().toString().substring(0, Math.min(20, j.getUpdatedAt().toString().length()))
                    : "";
            System.out.printf("%-38s  %-10s  %-8d  %-8s  %-20s  %s%n",
                    j.getId(), j.getState(), j.getAttempts(),
                    j.getExitCode() != null ? String.valueOf(j.getExitCode()) : "-",
                    updated, j.getCommand());
        }
    }
}
