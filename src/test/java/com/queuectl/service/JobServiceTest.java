package com.queuectl.service;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.exception.InvalidCommandException;
import com.queuectl.exception.JobNotFoundException;
import com.queuectl.logging.JobLogger;
import com.queuectl.repository.ExecutionLogRepository;
import com.queuectl.repository.JobRepository;
import com.queuectl.util.IdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock private JobRepository jobRepo;
    @Mock private ExecutionLogRepository logRepo;
    @Mock private JobLogger jobLogger;

    private JobService jobService;

    @BeforeEach
    void setUp() {
        IdGenerator idGenerator = new IdGenerator();
        jobService = new JobService(jobRepo, logRepo, idGenerator, jobLogger);
    }

    @Test
    void enqueue_validCommand_createsJob() {
        when(jobRepo.save(any(JobEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        JobEntity job = jobService.enqueue("echo hello", 3);

        assertNotNull(job.getId());
        assertEquals("echo hello", job.getCommand());
        assertEquals(State.PENDING, job.getState());
        assertEquals(0, job.getAttempts());
        assertEquals(3, job.getMaxRetries());
        verify(jobRepo).save(any(JobEntity.class));
        verify(jobLogger).log(eq(job.getId()), eq("INFO"), anyString());
    }

    @Test
    void enqueue_emptyCommand_throwsException() {
        assertThrows(InvalidCommandException.class, () -> jobService.enqueue("", 3));
        assertThrows(InvalidCommandException.class, () -> jobService.enqueue(null, 3));
        assertThrows(InvalidCommandException.class, () -> jobService.enqueue("   ", 3));
    }

    @Test
    void getById_notFound_throwsJobNotFoundException() {
        when(jobRepo.findById("nonexistent")).thenReturn(Optional.empty());
        assertThrows(JobNotFoundException.class, () -> jobService.getById("nonexistent"));
    }

    @Test
    void getById_found_returnsJob() {
        JobEntity job = new JobEntity("test-id", "echo test", 3);
        when(jobRepo.findById("test-id")).thenReturn(Optional.of(job));

        JobEntity result = jobService.getById("test-id");
        assertEquals("test-id", result.getId());
        assertEquals("echo test", result.getCommand());
    }

    @Test
    void listByState_nullState_returnsAll() {
        JobEntity j1 = new JobEntity("j1", "echo 1", 3);
        JobEntity j2 = new JobEntity("j2", "echo 2", 3);
        when(jobRepo.findAllOrdered()).thenReturn(List.of(j1, j2));

        List<JobEntity> result = jobService.listByState(null);
        assertEquals(2, result.size());
    }

    @Test
    void listByState_validState_returnsFiltered() {
        JobEntity j1 = new JobEntity("j1", "echo 1", 3);
        j1.setState(State.COMPLETED);
        when(jobRepo.findByStateOrdered(State.COMPLETED)).thenReturn(List.of(j1));

        List<JobEntity> result = jobService.listByState("COMPLETED");
        assertEquals(1, result.size());
        assertEquals(State.COMPLETED, result.get(0).getState());
    }

    @Test
    void listByState_invalidState_throwsException() {
        assertThrows(InvalidCommandException.class, () -> jobService.listByState("INVALID"));
    }

    @Test
    void claimNextJob_jobAvailable_claimsAndUpdates() {
        JobEntity job = new JobEntity("test-id", "echo test", 3);
        when(jobRepo.findClaimableJob(any(), anyLong())).thenReturn(Optional.of(job));
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Optional<JobEntity> claimed = jobService.claimNextJob();

        assertTrue(claimed.isPresent());
        assertEquals(State.PROCESSING, claimed.get().getState());
        verify(jobRepo).save(any(JobEntity.class));
    }

    @Test
    void claimNextJob_noJobAvailable_returnsEmpty() {
        when(jobRepo.findClaimableJob(any(), anyLong())).thenReturn(Optional.empty());
        Optional<JobEntity> claimed = jobService.claimNextJob();
        assertTrue(claimed.isEmpty());
    }

    @Test
    void markCompleted_setsAllFields() {
        JobEntity job = new JobEntity("test-id", "echo test", 3);
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        jobService.markCompleted(job, 0, "hello", "", 100L);

        assertEquals(State.COMPLETED, job.getState());
        assertEquals(0, job.getExitCode());
        assertEquals("hello", job.getStdout());
        assertEquals(100L, job.getDurationMs());
        assertNull(job.getLastError());
    }

    @Test
    void markFailed_incrementsAttempts() {
        JobEntity job = new JobEntity("test-id", "false", 2);
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        jobService.markFailed(job, "exit code 1", 1, "", "error", 50L);

        assertEquals(1, job.getAttempts());
        assertEquals("exit code 1", job.getLastError());
        assertEquals(1, job.getExitCode());
    }

    @Test
    void markDead_setsDeadState() {
        JobEntity job = new JobEntity("test-id", "false", 2);
        job.setAttempts(2);
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        jobService.markDead(job, "max retries exceeded");

        assertEquals(State.DEAD, job.getState());
        assertEquals(0, job.getNextRunAt());
    }

    @Test
    void scheduleRetry_setsFailedStateAndBackoff() {
        JobEntity job = new JobEntity("test-id", "false", 3);
        job.setAttempts(1);
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        jobService.scheduleRetry(job, 2000L);

        assertEquals(State.FAILED, job.getState());
        assertTrue(job.getNextRunAt() > System.currentTimeMillis());
    }

    @Test
    void resetForRetry_clearsAllFields() {
        JobEntity job = new JobEntity("test-id", "false", 3);
        job.setAttempts(3);
        job.setState(State.DEAD);
        job.setLastError("error");
        job.setExitCode(1);
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        jobService.resetForRetry(job);

        assertEquals(State.PENDING, job.getState());
        assertEquals(0, job.getAttempts());
        assertNull(job.getLastError());
        assertNull(job.getExitCode());
    }

    @Test
    void countByState_delegatesToRepo() {
        when(jobRepo.countByState(State.PENDING)).thenReturn(5L);
        assertEquals(5L, jobService.countByState(State.PENDING));
    }
}
