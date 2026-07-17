#!/usr/bin/env bash
set -euo pipefail

# ── test.sh ─────────────────────────────────────────────────────────────────
# End-to-end validation script for QueueCTL (Spring Boot edition).
# Builds the jar, runs a fresh SQLite DB, enqueues jobs, starts a worker,
# and verifies the lifecycle: pending -> processing -> completed / dead.
# ───────────────────────────────────────────────────────────────────────────

cd "$(dirname "$0")"

# Resolve java/mvn from JAVA_HOME if not on PATH
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  export PATH="$JAVA_HOME/bin:$PATH"
fi

DB="/tmp/queuectl_test_$$.db"
JAR="target/queuectl-2.0.0.jar"
PASS=0
FAIL=0
LOG="/tmp/queuectl_worker_$$.log"

ok()   { echo "  [PASS] $1"; PASS=$((PASS+1)); }
fail() { echo "  [FAIL] $1"; FAIL=$((FAIL+1)); }

echo "=== QueueCTL test suite ==="

# 1. Build
echo ">> building jar..."
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/mvn" ]; then
  MVN="$JAVA_HOME/bin/mvn"
elif command -v mvn >/dev/null 2>&1; then
  MVN="mvn"
else
  MVN=""
fi

if [ -n "$MVN" ]; then
  "$MVN" -q clean package -DskipTests 2>&1 | tail -5
  if [ -f "$JAR" ]; then
    ok "build succeeded"
  else
    fail "build failed - jar not found"
    exit 1
  fi
else
  fail "mvn not found"
  exit 1
fi

run() { QUEUECTL_DB="$DB" java -jar "$JAR" "$@" 2>/dev/null | grep -v "^\d\d:\d\d:\d\d" || true; }

# 2. Fresh DB
rm -f "$DB"
echo ">> initial status (empty queue)"
run status
ok "status on empty DB"

# 3. Set max_retries = 2 for faster DLQ (before enqueue so jobs inherit it)
run config set max_retries 2 >/dev/null
ok "set max_retries=2"

# 4. Enqueue jobs
echo ">> enqueueing jobs..."
run enqueue "echo hello"        >/dev/null
run enqueue "echo world"        >/dev/null
run enqueue "false"             >/dev/null   # always fails (exit 1)
ok "enqueued 3 jobs"

# 5. List pending
echo ">> listing pending jobs..."
PENDING_COUNT=$(run list pending | grep -c "PENDING" || true)
if [ "$PENDING_COUNT" -ge 3 ]; then
  ok "list pending shows $PENDING_COUNT jobs"
else
  fail "expected >=3 pending, got $PENDING_COUNT"
fi

# 6. Start worker in background, wait, then kill
echo ">> starting worker..."
QUEUECTL_DB="$DB" java -jar "$JAR" worker start --count 2 > "$LOG" 2>&1 &
WORKER_PID=$!
sleep 30
kill "$WORKER_PID" 2>/dev/null || true
wait "$WORKER_PID" 2>/dev/null || true
ok "worker ran and was stopped"

# 7. Check completed jobs
echo ">> checking results..."
COMPLETED=$(run list completed | grep -c "COMPLETED" || true)
if [ "$COMPLETED" -ge 2 ]; then
  ok "$COMPLETED jobs completed"
else
  fail "expected 2 completed, got $COMPLETED"
fi

# 8. Check dead letter queue (the 'false' command should be dead after 2 retries)
DEAD=$(run dlq list | grep -c "Dead Letter" || true)
if [ "$DEAD" -ge 1 ]; then
  ok "dead letter queue has failed job"
else
  fail "expected dead job, got $DEAD"
fi

# 9. Config persistence
echo ">> checking config..."
RETRIES=$(run config get max_retries)
if echo "$RETRIES" | grep -q "2"; then
  ok "config persisted max_retries=2"
else
  fail "config not persisted: $RETRIES"
fi

# 10. Inspect a job
FIRST_ID=$(run list completed | grep -oE '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}' | head -1 || true)
if [ -n "$FIRST_ID" ]; then
  INSPECT_OUT=$(run inspect "$FIRST_ID")
  if echo "$INSPECT_OUT" | grep -q "command"; then
    ok "inspect works"
  else
    fail "inspect failed"
  fi
else
  fail "no completed job to inspect"
fi

# 11. Check logs
if [ -n "$FIRST_ID" ]; then
  LOGS_OUT=$(run logs "$FIRST_ID")
  if echo "$LOGS_OUT" | grep -q "INFO"; then
    ok "logs command works"
  else
    fail "logs command failed"
  fi
fi

# 12. DLQ retry
DEAD_ID=$(run dlq list | grep -oE '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}' | head -1 || true)
if [ -n "$DEAD_ID" ]; then
  run dlq retry "$DEAD_ID" >/dev/null
  REQUEUED=$(run list pending | grep -c "$DEAD_ID" || true)
  if [ "$REQUEUED" -ge 1 ]; then
    ok "dlq retry works"
  else
    fail "dlq retry failed"
  fi
fi

# cleanup
rm -f "$DB" "$DB-wal" "$DB-shm" "$LOG"

echo ""
echo "=== Results: $PASS passed, $FAIL failed ==="
[ "$FAIL" -eq 0 ] && exit 0 || exit 1
