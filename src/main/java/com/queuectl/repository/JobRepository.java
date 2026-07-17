package com.queuectl.repository;

import com.queuectl.entity.JobEntity;
import com.queuectl.entity.JobEntity.State;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobRepository extends JpaRepository<JobEntity, String> {

    List<JobEntity> findByState(State state);

    @Query("SELECT j FROM JobEntity j WHERE j.state IN :states AND j.nextRunAt <= :now ORDER BY j.priority DESC, j.nextRunAt ASC, j.createdAt ASC LIMIT 1")
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<JobEntity> findClaimableJob(@Param("states") List<State> states, @Param("now") long now);

    long countByState(State state);

    @Query("SELECT j FROM JobEntity j ORDER BY j.createdAt DESC")
    List<JobEntity> findAllOrdered();

    @Query("SELECT j FROM JobEntity j WHERE j.state = :state ORDER BY j.createdAt DESC")
    List<JobEntity> findByStateOrdered(@Param("state") State state);
}
