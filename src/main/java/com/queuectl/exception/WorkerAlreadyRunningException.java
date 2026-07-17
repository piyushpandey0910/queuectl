package com.queuectl.exception;

public class WorkerAlreadyRunningException extends RuntimeException {
    public WorkerAlreadyRunningException(String message) {
        super(message);
    }
}
