package com.queuectl.config;

import com.queuectl.entity.ConfigEntity;
import com.queuectl.exception.ConfigurationException;
import com.queuectl.repository.ConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ConfigService {

    private static final Logger log = LoggerFactory.getLogger(ConfigService.class);

    public static final String KEY_MAX_RETRIES   = "max_retries";
    public static final String KEY_BACKOFF_BASE  = "backoff_base";
    public static final String KEY_TIMEOUT       = "timeout";

    private static final int DEFAULT_MAX_RETRIES  = 3;
    private static final int DEFAULT_BACKOFF_BASE = 2;
    private static final int DEFAULT_TIMEOUT      = 0;

    private final ConfigRepository repo;

    public ConfigService(ConfigRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void initDefaults() {
        setIfAbsent(KEY_MAX_RETRIES, String.valueOf(DEFAULT_MAX_RETRIES));
        setIfAbsent(KEY_BACKOFF_BASE, String.valueOf(DEFAULT_BACKOFF_BASE));
        setIfAbsent(KEY_TIMEOUT, String.valueOf(DEFAULT_TIMEOUT));
    }

    private void setIfAbsent(String key, String value) {
        if (repo.findById(key).isEmpty()) {
            repo.save(new ConfigEntity(key, value));
            log.info("Initialized config: {} = {}", key, value);
        }
    }

    @Transactional(readOnly = true)
    public String get(String key) {
        return repo.findById(key).map(ConfigEntity::getValue).orElse(null);
    }

    @Transactional(readOnly = true)
    public int getInt(String key, int defaultValue) {
        String value = get(key);
        if (value == null) return defaultValue;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            log.warn("Config '{}' has non-integer value '{}', using default {}", key, value, defaultValue);
            return defaultValue;
        }
    }

    @Transactional
    public void set(String key, String value) {
        validateConfig(key, value);
        repo.save(new ConfigEntity(key, value));
        log.info("Config set: {} = {}", key, value);
    }

    private void validateConfig(String key, String value) {
        if (key == null || key.isBlank()) {
            throw new ConfigurationException("Config key cannot be empty");
        }
        if (value == null || value.isBlank()) {
            throw new ConfigurationException("Config value cannot be empty for key: " + key);
        }
        switch (key) {
            case KEY_MAX_RETRIES -> {
                int v = parseIntSafe(value, key);
                if (v < 0) throw new ConfigurationException("max_retries cannot be negative: " + v);
            }
            case KEY_BACKOFF_BASE -> {
                int v = parseIntSafe(value, key);
                if (v < 1) throw new ConfigurationException("backoff_base must be >= 1: " + v);
            }
            case KEY_TIMEOUT -> {
                int v = parseIntSafe(value, key);
                if (v < 0) throw new ConfigurationException("timeout cannot be negative: " + v);
            }
            default -> log.debug("Setting non-standard config key: {}", key);
        }
    }

    private int parseIntSafe(String value, String key) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new ConfigurationException("Config '" + key + "' must be an integer, got: " + value);
        }
    }

    @Transactional(readOnly = true)
    public List<ConfigEntity> getAll() {
        return repo.findAllByOrderByKeyAsc();
    }

    @Transactional(readOnly = true)
    public int getMaxRetries() {
        return getInt(KEY_MAX_RETRIES, DEFAULT_MAX_RETRIES);
    }

    @Transactional(readOnly = true)
    public int getBackoffBase() {
        return getInt(KEY_BACKOFF_BASE, DEFAULT_BACKOFF_BASE);
    }

    @Transactional(readOnly = true)
    public int getTimeoutSeconds() {
        return getInt(KEY_TIMEOUT, DEFAULT_TIMEOUT);
    }
}
