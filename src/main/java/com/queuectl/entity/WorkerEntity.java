package com.queuectl.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "worker_registry")
public class WorkerEntity {

    @Id
    @Column(name = "pid", nullable = false)
    private Long pid;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "count", nullable = false)
    private int count = 1;

    @Column(name = "status", nullable = false)
    private String status = "running";

    @Column(name = "jobs_processed")
    private int jobsProcessed = 0;

    public WorkerEntity() {}

    public WorkerEntity(Long pid, int count) {
        this.pid = pid;
        this.count = count;
        this.startedAt = Instant.now();
    }

    public Long getPid() { return pid; }
    public void setPid(Long pid) { this.pid = pid; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getJobsProcessed() { return jobsProcessed; }
    public void setJobsProcessed(int jobsProcessed) { this.jobsProcessed = jobsProcessed; }
}
