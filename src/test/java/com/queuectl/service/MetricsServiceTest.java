package com.queuectl.service;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.entity.WorkerEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MetricsServiceTest {

    @Mock private JobService jobService;
    @Mock private WorkerService workerService;
    private MetricsService metricsService;

    @BeforeEach
    void setUp() {
        metricsService = new MetricsService(jobService, workerService);
    }

    @Test
    void computeMetrics_allStatesPopulated() {
        when(jobService.countByState(State.PENDING)).thenReturn(2L);
        when(jobService.countByState(State.PROCESSING)).thenReturn(1L);
        when(jobService.countByState(State.COMPLETED)).thenReturn(5L);
        when(jobService.countByState(State.FAILED)).thenReturn(1L);
        when(jobService.countByState(State.DEAD)).thenReturn(1L);
        when(jobService.listByState("COMPLETED")).thenReturn(List.of());
        when(workerService.getActiveWorkers()).thenReturn(List.of());

        var m = metricsService.computeMetrics();

        assertEquals(2L, m.get("pending"));
        assertEquals(1L, m.get("processing"));
        assertEquals(5L, m.get("completed"));
        assertEquals(1L, m.get("failed"));
        assertEquals(1L, m.get("dead"));
        assertEquals(10L, m.get("total"));
    }

    @Test
    void computeMetrics_withAvgExecutionTime() {
        JobEntity j1 = new JobEntity("j1", "echo 1", 3);
        j1.setDurationMs(100L);
        JobEntity j2 = new JobEntity("j2", "echo 2", 3);
        j2.setDurationMs(200L);

        when(jobService.countByState(any())).thenReturn(0L);
        when(jobService.countByState(State.COMPLETED)).thenReturn(2L);
        when(jobService.listByState("COMPLETED")).thenReturn(List.of(j1, j2));
        when(workerService.getActiveWorkers()).thenReturn(List.of());

        var m = metricsService.computeMetrics();

        assertEquals(150L, m.get("avgExecutionTimeMs"));
    }

    @Test
    void computeMetrics_successRate() {
        when(jobService.countByState(State.PENDING)).thenReturn(0L);
        when(jobService.countByState(State.PROCESSING)).thenReturn(0L);
        when(jobService.countByState(State.COMPLETED)).thenReturn(8L);
        when(jobService.countByState(State.FAILED)).thenReturn(1L);
        when(jobService.countByState(State.DEAD)).thenReturn(1L);
        when(jobService.listByState("COMPLETED")).thenReturn(List.of());
        when(workerService.getActiveWorkers()).thenReturn(List.of());

        var m = metricsService.computeMetrics();

        assertEquals("80.0%", m.get("successRate"));
    }

    @Test
    void computeMetrics_activeWorkers() {
        when(jobService.countByState(any())).thenReturn(0L);
        when(jobService.listByState("COMPLETED")).thenReturn(List.of());
        WorkerEntity w = new WorkerEntity(12345L, 3);
        when(workerService.getActiveWorkers()).thenReturn(List.of(w));

        var m = metricsService.computeMetrics();

        assertEquals(1, m.get("activeWorkers"));
        assertEquals(3, m.get("totalWorkerThreads"));
    }
}
