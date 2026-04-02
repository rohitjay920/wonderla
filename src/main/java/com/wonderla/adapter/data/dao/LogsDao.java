package com.wonderla.adapter.data.dao;

import com.wonderla.adapter.data.db.model.LogsEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public interface LogsDao {

    LogsEntity save(LogsEntity logsEntity);

    LogsEntity saveErrorResponse(LogsEntity logsEntity);

    LogsEntity saveSuccessResponse(LogsEntity logsEntity);

    Page<LogsEntity> findAll(Specification<LogsEntity> specification, Pageable pageable);

    List<LogsEntity> findAllEventLog(Specification<LogsEntity> specification);

    LogsEntity getLogById(int id);

    List<LogsEntity> getLogByReqIdID(String reqId);

    LogsEntity getLogByReqId(String reqId, boolean isModified);

}
