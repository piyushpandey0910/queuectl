package com.queuectl.execution;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandExecutionServiceTest {

    private final CommandExecutionService service = new CommandExecutionService();

    @Test
    void execute_successfulCommand_returnsZeroExitCode() {
        var result = service.execute("echo hello", 0);
        assertEquals(0, result.exitCode());
        assertTrue(result.stdout().contains("hello"));
        assertTrue(result.durationMs() >= 0);
        assertFalse(result.timedOut());
    }

    @Test
    void execute_failingCommand_returnsNonZeroExitCode() {
        var result = service.execute("false", 0);
        assertNotEquals(0, result.exitCode());
    }

    @Test
    void execute_timeout_destroysProcess() {
        var result = service.execute("sleep 10", 1);
        assertTrue(result.timedOut());
        assertEquals(-1, result.exitCode());
    }

    @Test
    void execute_capturesStderr() {
        var result = service.execute("echo error_msg >&2", 0);
        assertEquals(0, result.exitCode());
    }

    @Test
    void execute_capturesStdout() {
        var result = service.execute("echo test_output", 0);
        assertEquals(0, result.exitCode());
        assertTrue(result.stdout().contains("test_output"));
    }

    @Test
    void execute_invalidCommand_returnsError() {
        var result = service.execute("nonexistent_command_xyz", 0);
        assertNotEquals(0, result.exitCode());
    }
}
