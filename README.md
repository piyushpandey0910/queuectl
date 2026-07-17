# QueueCTL

A production-quality persistent background job queue CLI built with **Java 21**, **Spring Boot 3.x**, **Spring Data JPA**, **SQLite**, and **Picocli**.

Workers pull shell commands from a SQLite-backed queue, execute them with configurable timeouts, retry failures with exponential backoff, and move exhausted jobs to a dead-letter queue.

---

## Project Overview

QueueCTL is a CLI-based job queue system that provides reliable, persistent execution of shell commands with automatic retry, dead-letter handling, and worker management. It is designed for scenarios where you need durable, retryable execution of tasks (e.g., batch processing, data pipelines, system maintenance scripts) without a full message broker.

---

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────┐
│                         CLI Layer (Picocli)                         │
│  enqueue | list | status | worker | dlq | config | inspect | logs   │
└──────────────────────────┬──────────────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────────────┐
│                      Service Layer (Spring)                         │
│  JobService | ConfigService | WorkerService | MetricsService         │
│  CommandExecutionService | RetryService | DlqService                │
└──────────────────────────┬──────────────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────────────┐
│                    Persistence Layer (JPA + SQLite)                 │
│  JobRepository | ConfigRepository | WorkerRepository | LogRepository│
│                     SQLite (WAL mode, pessimistic locking)          │
└─────────────────────────────────────────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────────────┐
│                      Worker Layer (ExecutorService)                 │
│  WorkerManager → poll → claim → execute → retry/dead → repeat       │
│  StaleJobScheduler → periodic requeue of stuck jobs                 │
└─────────────────────────────────────────────────────────────────────┘
```

---

## Folder Structure

```
com.queuectl
├── QueueCtlApplication.java      # Spring Boot entry point
├── cli                           # Picocli CLI commands
│   ├── QueueCtlCommand.java      # Root command
│   ├── EnqueueCommand.java
│   ├── ListCommand.java
│   ├── StatusCommand.java
│   ├── WorkerCommand.java        # worker start/stop
│   ├── DlqCommand.java           # dlq list/retry/purge
│   ├── ConfigCommand.java        # config get/set
│   ├── InspectCommand.java
│   └── LogsCommand.java
├── config
│   ├── QueueCtlProperties.java   # @ConfigurationProperties
│   └── ConfigService.java        # Dynamic config management
├── entity
│   ├── JobEntity.java            # JPA entity with state machine
│   ├── WorkerEntity.java
│   ├── ConfigEntity.java
│   └── ExecutionLogEntity.java
├── repository
│   ├── JobRepository.java        # Spring Data JPA
│   ├── WorkerRepository.java
│   ├── ConfigRepository.java
│   └── ExecutionLogRepository.java
├── service
│   ├── JobService.java           # Core job lifecycle
│   ├── WorkerService.java        # Worker registry
│   └── MetricsService.java       # Execution statistics
├── worker
│   └── WorkerManager.java        # Thread pool, claim, execute
├── scheduler
│   └── StaleJobScheduler.java    # Requeue stuck jobs
├── execution
│   └── CommandExecutionService.java  # Process execution + timeout
├── retry
│   └── RetryService.java         # Exponential backoff
├── dlq
│   └── DlqService.java           # Dead letter queue operations
├── logging
│   └── JobLogger.java            # Structured job logs
├── util
│   ├── PlatformUtil.java         # Cross-platform OS detection
│   └── IdGenerator.java
└── exception
    ├── JobNotFoundException.java
    ├── InvalidCommandException.java
    ├── WorkerAlreadyRunningException.java
    ├── ConfigurationException.java
    ├── DatabaseException.java
    └── ExceptionHandler.java
```

---

## Technology Stack

| Component         | Technology                        |
|-------------------|-----------------------------------|
| Language          | Java 21                           |
| Framework         | Spring Boot 3.3.x                 |
| ORM               | Spring Data JPA + Hibernate       |
| Database          | SQLite (WAL mode)                 |
| CLI Framework     | Picocli 4.7.x                     |
| Build Tool        | Maven                             |
| Testing           | JUnit 5 + Mockito                 |
| Logging           | SLF4J + Logback                   |

---

## Job Lifecycle

```
pending → processing → completed
                │
                └──→ failed → (backoff) → processing ...
                      │
                      └──→ dead (after max_retries)
```

1. Job enqueued as `PENDING`
2. Worker claims job atomically → `PROCESSING`
3. Command executed:
   - Exit 0 → `COMPLETED`
   - Exit non-zero → `FAILED`, retry scheduled with backoff
4. After `max_retries` → `DEAD` (dead-letter queue)
5. DLQ jobs can be retried (`dlq retry`) or purged (`dlq purge`)

---

## Worker Lifecycle

1. `queuectl worker start --count N` registers the worker PID in the database
2. N threads poll for claimable jobs (PENDING or FAILED with expired backoff)
3. Each thread: claim → execute → update status → repeat
4. On shutdown (SIGTERM/SIGINT): graceful shutdown hook fires
   - Stop accepting new jobs
   - Wait for current jobs to finish (up to graceful-shutdown-timeout-s)
   - Deregister worker from registry
   - Exit cleanly

---

## Retry Flow

```
delay = min(backoff_base ^ attempt, 60) seconds
```

- `backoff_base` defaults to 2 (configurable via `config set backoff_base N`)
- `max_retries` defaults to 3 (configurable via `config set max_retries N`)
- Jobs with `nextRunAt > now` are skipped by the worker poll

---

## DLQ Flow

1. `queuectl dlq list` — view all dead-lettered jobs
2. `queuectl dlq retry <jobId>` — reset attempts/state/nextRunAt, re-enqueue
3. `queuectl dlq purge` — permanently remove all dead jobs

---

## Concurrency Strategy

- **Atomic job claiming**: `SELECT ... FOR UPDATE` (PESSIMISTIC_WRITE) with `LIMIT 1` ensures only one worker thread can claim a job at a time.
- **SQLite WAL mode**: Allows concurrent reads while a write transaction is in progress.
- **Pessimistic locking**: The `findClaimableJob` query acquires a write lock on the row before the transaction commits, preventing double-execution.
- **Stale job recovery**: `StaleJobScheduler` runs every 30s to requeue jobs stuck in `PROCESSING` (e.g., from a crashed worker).
- **Worker registry**: Worker PIDs are tracked; stale entries from crashed workers are cleaned up automatically.

---

## Setup

### Prerequisites

- Java 21+
- Maven 3.9+

### Build

```bash
mvn clean package
# produces target/queuectl-2.0.0.jar
```

### Run

```bash
java -jar target/queuectl-2.0.0.jar <command> [options]
```

### Environment Variables

| Variable      | Default       | Description                    |
|---------------|---------------|--------------------------------|
| `QUEUECTL_DB` | `queuectl.db` | Path to SQLite database file   |

---

## Example CLI Commands

```bash
# Enqueue jobs
queuectl enqueue "echo hello"
queuectl enqueue "sleep 5 && echo done"

# List jobs
queuectl list
queuectl list pending
queuectl list completed

# Show queue status with metrics
queuectl status

# Start worker with 2 threads
queuectl worker start --count 2

# Stop running workers
queuectl worker stop

# Inspect a specific job
queuectl inspect <job-id>

# View execution logs for a job
queuectl logs <job-id>

# Dead letter queue
queuectl dlq list
queuectl dlq retry <job-id>
queuectl dlq purge

# Configuration
queuectl config get
queuectl config get max_retries
queuectl config set max_retries 5
queuectl config set backoff_base 3
queuectl config set timeout 30

# Help
queuectl help
```

---

## Configuration

| Key            | Default | Description                              |
|----------------|---------|------------------------------------------|
| `max_retries`  | `3`     | Max attempts before a job goes to DLQ    |
| `backoff_base` | `2`     | Base for exponential backoff (seconds)   |
| `timeout`      | `0`     | Job timeout in seconds (0 = no timeout)  |

---

## Testing

```bash
mvn test
```

### Test Coverage

| Test Class                    | Coverage Area                          |
|-------------------------------|----------------------------------------|
| `JobServiceTest`              | Enqueue, claim, complete, fail, retry  |
| `ConfigServiceTest`           | Get/set, validation, defaults          |
| `CommandExecutionServiceTest`| Execution, stdout/stderr, timeout      |
| `RetryServiceTest`            | Backoff calculation, retry decision    |
| `DlqServiceTest`              | List, retry, purge, error cases        |
| `WorkerServiceTest`           | Register, deregister, stuck job requeue|
| `MetricsServiceTest`          | Counts, avg duration, success rate     |
| `PlatformUtilTest`            | OS detection, shell command, PID check|

### End-to-End Test

```bash
./test.sh
```

---

## Known Limitations

- SQLite has a single-writer limitation; very high concurrency may cause lock contention.
- Worker `stop` sends a signal to the worker PID; on Windows, `taskkill` semantics differ.
- No REST API yet (architecture is designed for future REST compatibility).
- No distributed locking across multiple machines (single-process workers only).

---

## Future Improvements

- REST API layer for remote job management
- Job priorities (partially implemented in entity, not yet in CLI)
- Scheduled jobs with `runAt` support
- Web dashboard for queue monitoring
- Export metrics as JSON/Prometheus
- Colored CLI output with progress indicators
- Pause/resume worker without full shutdown
- Job cancellation support
- Multi-machine distributed locking
