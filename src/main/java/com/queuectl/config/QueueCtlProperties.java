package com.queuectl.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "queuectl")
public class QueueCtlProperties {

    private long pollIntervalMs = 500;
    private int gracefulShutdownTimeoutS = 10;

    public long getPollIntervalMs() { return pollIntervalMs; }
    public void setPollIntervalMs(long pollIntervalMs) { this.pollIntervalMs = pollIntervalMs; }

    public int getGracefulShutdownTimeoutS() { return gracefulShutdownTimeoutS; }
    public void setGracefulShutdownTimeoutS(int gracefulShutdownTimeoutS) { this.gracefulShutdownTimeoutS = gracefulShutdownTimeoutS; }
}
