package com.queuectl.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlatformUtilTest {

    @Test
    void current_returnsValidOS() {
        PlatformUtil.OS os = PlatformUtil.current();
        assertNotNull(os);
    }

    @Test
    void shellCommand_returnsNonEmptyArray() {
        String[] cmd = PlatformUtil.shellCommand("echo test");
        assertNotNull(cmd);
        assertTrue(cmd.length >= 2);
    }

    @Test
    void shellCommand_windowsReturnsCmdArray() {
        // This test only verifies on Windows; on other platforms it tests sh -c
        String[] cmd = PlatformUtil.shellCommand("echo test");
        if (PlatformUtil.current() == PlatformUtil.OS.WINDOWS) {
            assertEquals("cmd", cmd[0]);
            assertEquals("/c", cmd[1]);
        } else {
            assertEquals("sh", cmd[0]);
            assertEquals("-c", cmd[1]);
        }
    }

    @Test
    void isProcessAlive_negativePid_returnsFalse() {
        assertFalse(PlatformUtil.isProcessAlive(-1));
    }

    @Test
    void isProcessAlive_zeroPid_returnsFalse() {
        assertFalse(PlatformUtil.isProcessAlive(0));
    }

    @Test
    void isProcessAlive_currentPid_returnsTrue() {
        long pid = ProcessHandle.current().pid();
        assertTrue(PlatformUtil.isProcessAlive(pid));
    }
}
