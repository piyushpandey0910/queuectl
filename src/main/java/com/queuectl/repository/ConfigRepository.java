package com.queuectl.repository;

import com.queuectl.entity.ConfigEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConfigRepository extends JpaRepository<ConfigEntity, String> {
    List<ConfigEntity> findAllByOrderByKeyAsc();
}
