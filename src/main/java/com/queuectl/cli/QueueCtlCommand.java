package com.queuectl.cli;

import org.springframework.stereotype.Component;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Component
@Command(
        name = "queuectl",
        mixinStandardHelpOptions = true,
        version = "QueueCTL 2.0.0",
        description = "Persistent background job queue CLI (Java 21 + Spring Boot + SQLite)",
        subcommands = {
                EnqueueCommand.class,
                ListCommand.class,
                StatusCommand.class,
                WorkerCommand.class,
                DlqCommand.class,
                ConfigCommand.class,
                InspectCommand.class,
                LogsCommand.class
        }
)
public class QueueCtlCommand implements Runnable {

    @CommandLine.Spec
    CommandLine.Model.CommandSpec spec;

    @Override
    public void run() {
        spec.commandLine().usage(System.out);
    }
}
