package com.queuectl.cli;

import com.queuectl.worker.WorkerManager;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Component
@Command(name = "worker", description = "Worker commands", mixinStandardHelpOptions = true,
        subcommands = {WorkerCommand.StartCommand.class, WorkerCommand.StopCommand.class})
public class WorkerCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("Usage: queuectl worker [start|stop]");
    }

    @Component
    @Command(name = "start", description = "Start worker process", mixinStandardHelpOptions = true)
    public static class StartCommand implements Runnable {

        private final WorkerManager workerManager;

        @Option(names = {"--count", "-c"}, description = "Number of worker threads (default: 1)", defaultValue = "1")
        private int count;

        public StartCommand(WorkerManager workerManager) {
            this.workerManager = workerManager;
        }

        @Override
        public void run() {
            if (count < 1) {
                System.err.println("Error: --count must be >= 1");
                System.exit(1);
            }
            workerManager.start(count);
        }
    }

    @Component
    @Command(name = "stop", description = "Stop all running workers gracefully", mixinStandardHelpOptions = true)
    public static class StopCommand implements Runnable {

        private final com.queuectl.service.WorkerService workerService;

        public StopCommand(com.queuectl.service.WorkerService workerService) {
            this.workerService = workerService;
        }

        @Override
        public void run() {
            var workers = workerService.getActiveWorkers();
            if (workers.isEmpty()) {
                System.out.println("No active workers found.");
                return;
            }
            for (var w : workers) {
                try {
                    Runtime.getRuntime().exec("kill " + w.getPid());
                    System.out.println("Sent stop signal to worker PID " + w.getPid());
                } catch (Exception e) {
                    System.err.println("Failed to stop worker PID " + w.getPid() + ": " + e.getMessage());
                }
            }
        }
    }
}
