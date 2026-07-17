package com.queuectl.service;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import com.queuectl.entity.WorkerEntity;
import com.queuectl.repository.JobRepository;
import com.queuectl.repository.WorkerRepository;
import com.queuectl.util.PlatformUtil;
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
class WorkerServiceTest {

    @Mock private WorkerRepository workerRepo;
    @Mock private JobRepository jobRepo;
    private WorkerService workerService;

    @BeforeEach
    void setUp() {
        workerService = new WorkerService(workerRepo, jobRepo);
    }

    @Test
    void register_newWorker_savesWorker() {
        long pid = ProcessHandle.current().pid();
        when(workerRepo.findByStatus("running")).thenReturn(List.of());
        when(workerRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        workerService.register(pid, 2);

        verify(workerRepo).save(any(WorkerEntity.class));
    }

    @Test
    void register_staleWorkerRemovesFirst() {
        long stalePid = 999999;
        WorkerEntity stale = new WorkerEntity(stalePid, 1);
        stale.setStatus("running");
        when(workerRepo.findByStatus("running")).thenReturn(List.of(stale));
        when(workerRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        workerService.register(ProcessHandle.current().pid(), 1);

        verify(workerRepo).delete(stale);
    }

    @Test
    void deregister_updatesStatus() {
        long pid = 12345L;
        WorkerEntity worker = new WorkerEntity(pid, 1);
        when(workerRepo.findById(pid)).thenReturn(Optional.of(worker));
        when(workerRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        workerService.deregister(pid);

        assertEquals("stopped", worker.getStatus());
    }

    @Test
    void updateProcessedCount_updatesCount() {
        long pid = 12345L;
        WorkerEntity worker = new WorkerEntity(pid, 2);
        when(workerRepo.findById(pid)).thenReturn(Optional.of(worker));
        when(workerRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        workerService.updateProcessedCount(pid, 5);

        assertEquals(5, worker.getJobsProcessed());
    }

    @Test
    void getStuckJobs_returnsProcessingJobs() {
        JobEntity j = new JobEntity("j1", "echo test", 3);
        j.setState(State.PROCESSING);
        when(jobRepo.findByState(State.PROCESSING)).thenReturn(List.of(j));

        List<JobEntity> stuck = workerService.getStuckJobs();
        assertEquals(1, stuck.size());
    }

    @Test
    void requeueStuckJobs_setsPending() {
        JobEntity j = new JobEntity("j1", "echo test", 3);
        j.setState(State.PROCESSING);
        when(jobRepo.findByState(State.PROCESSING)).thenReturn(List.of(j));
        when(jobRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        workerService.requeueStuckJobs();

        assertEquals(State.PENDING, j.getState());
    }
}
