package com.queuectl.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "execution_logs")
public class ExecutionLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id")
    private JobEntity job;

    @Column(name = "job_id_str", nullable = false)
    private String jobId;

    @Column(name = "level_str", nullable = false)
    private String level;

    @Column(name = "message", nullable = false)
    @Lob
    private String message;

    @Column(name = "timestamp", nullable = false)
    private Instant timestamp;

    public ExecutionLogEntity() {}

    public ExecutionLogEntity(String jobId, String level, String message) {
        this.jobId = jobId;
        this.level = level;
        this.message = message;
        this.timestamp = Instant.now();
    }

    public Long getLogId() { return logId; }
    public void setLogId(Long logId) { this.logId = logId; }

    public JobEntity getJob() { return job; }
    public void setJob(JobEntity job) { this.job = job; }

    public String getJobId() { return jobId; }
    public void setJobId(String jobId) { this.jobId = jobId; }

    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
