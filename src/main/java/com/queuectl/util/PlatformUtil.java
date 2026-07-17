package com.queuectl.util;

import java.util.Locale;

public final class PlatformUtil {

    private PlatformUtil() {}

    public enum OS { WINDOWS, LINUX, MAC, OTHER }

    private static final OS CURRENT = detect();

    private static OS detect() {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (osName.contains("win")) return OS.WINDOWS;
        if (osName.contains("mac")) return OS.MAC;
        if (osName.contains("nix") || osName.contains("nux") || osName.contains("aix")) return OS.LINUX;
        return OS.OTHER;
    }

    public static OS current() { return CURRENT; }

    public static String[] shellCommand(String command) {
        return switch (CURRENT) {
            case WINDOWS -> new String[]{"cmd", "/c", command};
            case LINUX, MAC, OTHER -> new String[]{"sh", "-c", command};
        };
    }

    public static boolean isProcessAlive(long pid) {
        if (pid <= 0) return false;
        try {
            ProcessBuilder pb = switch (CURRENT) {
                case WINDOWS -> new ProcessBuilder("tasklist", "/FI", "PID eq " + pid);
                default -> new ProcessBuilder("kill", "-0", String.valueOf(pid));
            };
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            return proc.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
