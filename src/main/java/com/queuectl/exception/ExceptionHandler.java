package com.queuectl.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ExceptionHandler.class);

    private ExceptionHandler() {}

    public static String format(Exception e) {
        if (e instanceof JobNotFoundException) {
            return "Error: " + e.getMessage();
        }
        if (e instanceof InvalidCommandException) {
            return "Error: " + e.getMessage();
        }
        if (e instanceof WorkerAlreadyRunningException) {
            return "Error: " + e.getMessage();
        }
        if (e instanceof ConfigurationException) {
            return "Config Error: " + e.getMessage();
        }
        if (e instanceof DatabaseException) {
            return "Database Error: " + e.getMessage();
        }
        log.error("Unexpected error", e);
        return "Error: " + e.getMessage();
    }
}
