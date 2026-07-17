package com.queuectl.cli;

import com.queuectl.dlq.DlqService;
import com.queuectl.entity.JobEntity;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

@Component
@Command(name = "dlq", description = "Dead letter queue operations", mixinStandardHelpOptions = true,
        subcommands = {DlqCommand.ListSubCommand.class, DlqCommand.RetrySubCommand.class, DlqCommand.PurgeSubCommand.class})
public class DlqCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("Usage: queuectl dlq [list|retry|purge]");
    }

    @Component
    @Command(name = "list", description = "List dead letter queue jobs", mixinStandardHelpOptions = true)
    public static class ListSubCommand implements Runnable {

        private final DlqService dlqService;

        public ListSubCommand(DlqService dlqService) {
            this.dlqService = dlqService;
        }

        @Override
        public void run() {
            var dead = dlqService.listDeadJobs();
            if (dead.isEmpty()) {
                System.out.println("Dead letter queue is empty.");
                return;
            }
            System.out.println("=== Dead Letter Queue (" + dead.size() + " jobs) ===");
            for (JobEntity j : dead) {
                System.out.printf("  %s  attempts=%d  cmd='%s'%n", j.getId(), j.getAttempts(), j.getCommand());
                if (j.getLastError() != null) {
                    System.out.printf("    error: %s%n", j.getLastError());
                }
            }
        }
    }

    @Component
    @Command(name = "retry", description = "Retry a dead-lettered job", mixinStandardHelpOptions = true)
    public static class RetrySubCommand implements Runnable {

        private final DlqService dlqService;

        @Parameters(paramLabel = "JOB_ID", description = "Job ID to retry", arity = "1")
        private String jobId;

        public RetrySubCommand(DlqService dlqService) {
            this.dlqService = dlqService;
        }

        @Override
        public void run() {
            dlqService.retryJob(jobId);
            System.out.println("Job " + jobId + " reset for retry.");
        }
    }

    @Component
    @Command(name = "purge", description = "Purge all dead-lettered jobs", mixinStandardHelpOptions = true)
    public static class PurgeSubCommand implements Runnable {

        private final DlqService dlqService;

        public PurgeSubCommand(DlqService dlqService) {
            this.dlqService = dlqService;
        }

        @Override
        public void run() {
            int purged = dlqService.purge();
            System.out.println("Purged " + purged + " dead jobs.");
        }
    }
}
