package com.queuectl.service;

import com.queuectl.config.ConfigService;
import com.queuectl.entity.ConfigEntity;
import com.queuectl.exception.ConfigurationException;
import com.queuectl.repository.ConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfigServiceTest {

    @Mock private ConfigRepository repo;
    private ConfigService configService;

    @BeforeEach
    void setUp() {
        configService = new ConfigService(repo);
    }

    @Test
    void initDefaults_insertsMissingKeys() {
        when(repo.findById(any())).thenReturn(Optional.empty());
        configService.initDefaults();
        verify(repo, times(3)).save(any(ConfigEntity.class));
    }

    @Test
    void getMaxRetries_returnsValue() {
        when(repo.findById("max_retries")).thenReturn(Optional.of(new ConfigEntity("max_retries", "5")));
        assertEquals(5, configService.getMaxRetries());
    }

    @Test
    void getMaxRetries_returnsDefaultOnMissing() {
        when(repo.findById("max_retries")).thenReturn(Optional.empty());
        assertEquals(3, configService.getMaxRetries());
    }

    @Test
    void getMaxRetries_returnsDefaultOnInvalid() {
        when(repo.findById("max_retries")).thenReturn(Optional.of(new ConfigEntity("max_retries", "abc")));
        assertEquals(3, configService.getMaxRetries());
    }

    @Test
    void set_validValue_persists() {
        configService.set("max_retries", "5");
        verify(repo).save(any(ConfigEntity.class));
    }

    @Test
    void set_negativeMaxRetries_throwsException() {
        assertThrows(ConfigurationException.class, () -> configService.set("max_retries", "-1"));
    }

    @Test
    void set_invalidInteger_throwsException() {
        assertThrows(ConfigurationException.class, () -> configService.set("max_retries", "abc"));
    }

    @Test
    void set_backoffBaseLessThanOne_throwsException() {
        assertThrows(ConfigurationException.class, () -> configService.set("backoff_base", "0"));
    }

    @Test
    void set_negativeTimeout_throwsException() {
        assertThrows(ConfigurationException.class, () -> configService.set("timeout", "-5"));
    }

    @Test
    void set_emptyKey_throwsException() {
        assertThrows(ConfigurationException.class, () -> configService.set("", "value"));
    }

    @Test
    void set_emptyValue_throwsException() {
        assertThrows(ConfigurationException.class, () -> configService.set("max_retries", ""));
    }

    @Test
    void get_returnsValue() {
        when(repo.findById("backoff_base")).thenReturn(Optional.of(new ConfigEntity("backoff_base", "3")));
        assertEquals("3", configService.get("backoff_base"));
    }

    @Test
    void get_missingKey_returnsNull() {
        when(repo.findById("nonexistent")).thenReturn(Optional.empty());
        assertNull(configService.get("nonexistent"));
    }

    @Test
    void getAll_returnsAllConfigs() {
        when(repo.findAllByOrderByKeyAsc()).thenReturn(List.of(
                new ConfigEntity("backoff_base", "2"),
                new ConfigEntity("max_retries", "3")
        ));
        List<ConfigEntity> all = configService.getAll();
        assertEquals(2, all.size());
    }

    @Test
    void getTimeoutSeconds_returnsValue() {
        when(repo.findById("timeout")).thenReturn(Optional.of(new ConfigEntity("timeout", "30")));
        assertEquals(30, configService.getTimeoutSeconds());
    }

    @Test
    void getTimeoutSeconds_returnsDefaultOnMissing() {
        when(repo.findById("timeout")).thenReturn(Optional.empty());
        assertEquals(0, configService.getTimeoutSeconds());
    }
}
