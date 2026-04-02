package com.wonderla.adapter.data.db.repository;

import com.wonderla.adapter.data.db.model.LogsEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface EventLogRepository extends JpaRepository<LogsEntity, Integer>, JpaSpecificationExecutor<LogsEntity> {

    Optional<List<LogsEntity>> findByReqId(String reqId);

    LogsEntity findFirstByReqIdAndIsModified(String reqId, boolean isModified);

}