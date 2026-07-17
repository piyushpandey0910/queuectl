package com.queuectl.repository;

import com.queuectl.entity.WorkerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkerRepository extends JpaRepository<WorkerEntity, Long> {

    List<WorkerEntity> findByStatus(String status);
}
