package com.queuectl;

import com.queuectl.cli.QueueCtlCommand;
import com.queuectl.config.ConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import picocli.CommandLine;
import picocli.spring.PicocliSpringFactory;

@SpringBootApplication
@EnableScheduling
public class QueueCtlApplication {

    private static final Logger log = LoggerFactory.getLogger(QueueCtlApplication.class);

    public static void main(String[] args) {
        int exitCode = SpringApplication.exit(
                SpringApplication.run(QueueCtlApplication.class, args));
        System.exit(exitCode);
    }

    @Bean
    CommandLineRunner cliRunner(QueueCtlCommand command, ConfigService configService,
                                CommandLine.IFactory factory) {
        return args -> {
            configService.initDefaults();
            CommandLine cmd = new CommandLine(command, factory);
            cmd.setExitCodeExceptionMapper(ex -> 1);
            cmd.setExecutionExceptionHandler((ex, cmdLine, parseResult) -> {
                System.err.println(formatException(ex));
                return 1;
            });
            int exitCode = cmd.execute(args);
            if (exitCode != 0) {
                System.exit(exitCode);
            }
        };
    }

    private static String formatException(Exception e) {
        String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        if (e instanceof com.queuectl.exception.JobNotFoundException) {
            return "Error: " + msg;
        }
        if (e instanceof com.queuectl.exception.InvalidCommandException) {
            return "Error: " + msg;
        }
        if (e instanceof com.queuectl.exception.WorkerAlreadyRunningException) {
            return "Error: " + msg;
        }
        if (e instanceof com.queuectl.exception.ConfigurationException) {
            return "Config Error: " + msg;
        }
        if (e instanceof com.queuectl.exception.DatabaseException) {
            return "Database Error: " + msg;
        }
        log.error("Unexpected error", e);
        return "Error: " + msg;
    }
}
