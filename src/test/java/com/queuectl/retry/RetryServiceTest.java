package com.queuectl.retry;

import com.queuectl.config.ConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RetryServiceTest {

    @Mock private ConfigService configService;
    private RetryService retryService;

    @BeforeEach
    void setUp() {
        retryService = new RetryService(configService);
    }

    @Test
    void computeBackoffMs_attempt1_base2() {
        when(configService.getBackoffBase()).thenReturn(2);
        long backoff = retryService.computeBackoffMs(1);
        assertEquals(2000, backoff);
    }

    @Test
    void computeBackoffMs_attempt2_base2() {
        when(configService.getBackoffBase()).thenReturn(2);
        long backoff = retryService.computeBackoffMs(2);
        assertEquals(4000, backoff);
    }

    @Test
    void computeBackoffMs_cappedAt60s() {
        when(configService.getBackoffBase()).thenReturn(10);
        long backoff = retryService.computeBackoffMs(10);
        assertTrue(backoff <= 60000);
    }

    @Test
    void shouldRetry_attemptsLessThanMax_returnsTrue() {
        assertTrue(retryService.shouldRetry(1, 3));
    }

    @Test
    void shouldRetry_attemptsEqualToMax_returnsFalse() {
        assertFalse(retryService.shouldRetry(3, 3));
    }

    @Test
    void shouldRetry_attemptsGreaterThanMax_returnsFalse() {
        assertFalse(retryService.shouldRetry(5, 3));
    }

    @Test
    void computeBackoffMs_attempt0_base2() {
        when(configService.getBackoffBase()).thenReturn(2);
        long backoff = retryService.computeBackoffMs(0);
        assertEquals(1000, backoff);
    }
}
