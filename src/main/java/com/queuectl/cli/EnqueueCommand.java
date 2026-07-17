package com.queuectl.cli;

import com.queuectl.config.ConfigService;
import com.queuectl.entity.JobEntity;
import com.queuectl.service.JobService;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

@Component
@Command(name = "enqueue", description = "Enqueue a shell command for execution", mixinStandardHelpOptions = true)
public class EnqueueCommand implements Runnable {

    private final JobService jobService;
    private final ConfigService configService;

    @Parameters(paramLabel = "COMMAND", description = "Shell command to execute", arity = "1..*")
    private String[] commandParts;

    public EnqueueCommand(JobService jobService, ConfigService configService) {
        this.jobService = jobService;
        this.configService = configService;
    }

    @Override
    public void run() {
        String command = String.join(" ", commandParts);
        int maxRetries = configService.getMaxRetries();
        JobEntity job = jobService.enqueue(command, maxRetries);
        System.out.println("Enqueued job " + job.getId() + " : " + command);
    }
}
