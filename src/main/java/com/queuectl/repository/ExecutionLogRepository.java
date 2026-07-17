package com.queuectl.repository;

import com.queuectl.entity.ExecutionLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExecutionLogRepository extends JpaRepository<ExecutionLogEntity, Long> {

    List<ExecutionLogEntity> findByJobIdOrderByTimestampAsc(String jobId);
}
