package com.queuectl.dlq;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.exception.JobNotFoundException;
import com.queuectl.logging.JobLogger;
import com.queuectl.repository.JobRepository;
import com.queuectl.service.JobService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DlqServiceTest {

    @Mock private JobRepository jobRepo;
    @Mock private JobService jobService;
    @Mock private JobLogger jobLogger;

    @InjectMocks
    private DlqService dlqService;

    @Test
    void listDeadJobs_returnsDeadJobs() {
        JobEntity job = new JobEntity("j1", "false", 3);
        job.setState(State.DEAD);
        when(jobRepo.findByStateOrdered(State.DEAD)).thenReturn(List.of(job));

        List<JobEntity> result = dlqService.listDeadJobs();
        assertEquals(1, result.size());
        assertEquals(State.DEAD, result.get(0).getState());
    }

    @Test
    void retryJob_notFound_throwsException() {
        when(jobRepo.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(JobNotFoundException.class, () -> dlqService.retryJob("nonexistent"));
    }

    @Test
    void retryJob_notDeadState_throwsException() {
        JobEntity job = new JobEntity("j1", "echo test", 3);
        job.setState(State.COMPLETED);
        when(jobRepo.findById("j1")).thenReturn(Optional.of(job));

        assertThrows(IllegalStateException.class, () -> dlqService.retryJob("j1"));
    }

    @Test
    void retryJob_deadState_resets() {
        JobEntity job = new JobEntity("j1", "false", 3);
        job.setState(State.DEAD);
        job.setAttempts(3);
        when(jobRepo.findById("j1")).thenReturn(Optional.of(job));

        dlqService.retryJob("j1");

        verify(jobService).resetForRetry(job);
    }

    @Test
    void purge_removesAllDeadJobs() {
        JobEntity j1 = new JobEntity("j1", "false", 3);
        j1.setState(State.DEAD);
        JobEntity j2 = new JobEntity("j2", "false", 3);
        j2.setState(State.DEAD);
        when(jobRepo.findByStateOrdered(State.DEAD)).thenReturn(List.of(j1, j2));

        int purged = dlqService.purge();
        assertEquals(2, purged);
        verify(jobRepo).delete(j1);
        verify(jobRepo).delete(j2);
    }

    @Test
    void purge_emptyQueue_returnsZero() {
        when(jobRepo.findByStateOrdered(State.DEAD)).thenReturn(List.of());
        assertEquals(0, dlqService.purge());
    }
}
