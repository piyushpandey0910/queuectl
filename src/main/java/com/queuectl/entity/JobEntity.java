package com.queuectl.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "jobs")
public class JobEntity {

    public enum State {
        PENDING, PROCESSING, COMPLETED, FAILED, DEAD
    }

    @Id
    @Column(name = "id", nullable = false)
    private String id;

    @Column(name = "command", nullable = false)
    private String command;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false)
    private State state = State.PENDING;

    @Column(name = "attempts", nullable = false)
    private int attempts = 0;

    @Column(name = "max_retries", nullable = false)
    private int maxRetries = 3;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "next_run_at", nullable = false)
    private long nextRunAt = 0;

    @Column(name = "priority", nullable = false)
    private int priority = 0;

    @Column(name = "exit_code")
    private Integer exitCode;

    @Column(name = "stdout")
    @Lob
    private String stdout;

    @Column(name = "stderr")
    @Lob
    private String stderr;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "worker_pid")
    private Long workerPid;

    @OneToMany(mappedBy = "job", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExecutionLogEntity> executionLogs = new ArrayList<>();

    public JobEntity() {}

    public JobEntity(String id, String command, int maxRetries) {
        this.id = id;
        this.command = command;
        this.maxRetries = maxRetries;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCommand() { return command; }
    public void setCommand(String command) { this.command = command; }

    public State getState() { return state; }
    public void setState(State state) { this.state = state; }

    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }

    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }

    public long getNextRunAt() { return nextRunAt; }
    public void setNextRunAt(long nextRunAt) { this.nextRunAt = nextRunAt; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public Integer getExitCode() { return exitCode; }
    public void setExitCode(Integer exitCode) { this.exitCode = exitCode; }

    public String getStdout() { return stdout; }
    public void setStdout(String stdout) { this.stdout = stdout; }

    public String getStderr() { return stderr; }
    public void setStderr(String stderr) { this.stderr = stderr; }

    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public Long getWorkerPid() { return workerPid; }
    public void setWorkerPid(Long workerPid) { this.workerPid = workerPid; }

    public List<ExecutionLogEntity> getExecutionLogs() { return executionLogs; }
    public void setExecutionLogs(List<ExecutionLogEntity> logs) { this.executionLogs = logs; }
}
