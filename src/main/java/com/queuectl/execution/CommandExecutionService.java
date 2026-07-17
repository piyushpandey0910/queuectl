package com.queuectl.execution;

import com.queuectl.util.PlatformUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class CommandExecutionService {

    private static final Logger log = LoggerFactory.getLogger(CommandExecutionService.class);

    public record ExecutionResult(int exitCode, String stdout, String stderr, long durationMs, boolean timedOut) {}

    public ExecutionResult execute(String command, int timeoutSeconds) {
        long start = System.currentTimeMillis();
        String[] cmd = PlatformUtil.shellCommand(command);
        log.info("Executing command on {}: {}", PlatformUtil.current(), command);

        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(false);
            process = pb.start();

            boolean finished;
            if (timeoutSeconds > 0) {
                finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            } else {
                process.waitFor();
                finished = true;
            }

            if (!finished) {
                process.destroyForcibly();
                long duration = System.currentTimeMillis() - start;
                String stdout = readStream(process.getInputStream());
                String stderr = readStream(process.getErrorStream());
                log.warn("Command timed out after {}s: {}", timeoutSeconds, command);
                return new ExecutionResult(-1, stdout, stderr, duration, true);
            }

            int exitCode = process.exitValue();
            long duration = System.currentTimeMillis() - start;
            String stdout = readStream(process.getInputStream());
            String stderr = readStream(process.getErrorStream());

            return new ExecutionResult(exitCode, stdout, stderr, duration, false);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            long duration = System.currentTimeMillis() - start;
            if (process != null) process.destroyForcibly();
            return new ExecutionResult(-1, "", "Interrupted", duration, false);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - start;
            log.error("Failed to execute command: {}", e.getMessage());
            return new ExecutionResult(-1, "", e.getMessage(), duration, false);
        }
    }

    private String readStream(java.io.InputStream is) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (Exception e) {
            return "";
        }
    }
}
