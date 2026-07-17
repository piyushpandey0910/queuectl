package com.queuectl.retry;

import com.queuectl.config.ConfigService;
import org.springframework.stereotype.Service;

@Service
public class RetryService {

    private static final long MAX_BACKOFF_MS = 60_000;

    private final ConfigService configService;

    public RetryService(ConfigService configService) {
        this.configService = configService;
    }

    public long computeBackoffMs(int attempt) {
        int base = configService.getBackoffBase();
        double seconds = Math.pow(base, attempt);
        if (seconds > 60) seconds = 60;
        return (long) (seconds * 1000);
    }

    public boolean shouldRetry(int attempts, int maxRetries) {
        return attempts < maxRetries;
    }
}
