package com.wonderla.adapter.data.dao.impl;

import com.wonderla.adapter.data.dao.LogsDao;
import com.wonderla.adapter.data.db.model.LogsEntity;
import com.wonderla.adapter.data.db.repository.EventLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.NoSuchElementException;

@RequiredArgsConstructor
@Repository
@Slf4j
public class LogsDaoImpl implements LogsDao {

    private final EventLogRepository eventLogRepository;

    @Override
    public LogsEntity save(LogsEntity logsEntity) {
        log.info("[save] Saving log entry: {}", logsEntity);
        return eventLogRepository.save(logsEntity);
    }

    @Override
    public LogsEntity saveErrorResponse(LogsEntity logsEntity) {
        log.info("[saveErrorResponse] Saving error responseFromTarget log for reqId: {}", logsEntity.getReqId());
        return eventLogRepository.save(logsEntity);
    }

    @Override
    public LogsEntity saveSuccessResponse(LogsEntity logsEntity) {
        log.info("[saveSuccessResponse] Saving success responseFromTarget log for reqId: {}", logsEntity.getReqId());
        return eventLogRepository.save(logsEntity);
    }

    @Override
    public Page<LogsEntity> findAll(Specification<LogsEntity> specification, Pageable pageable) {
        log.info("[findAll] Retrieving paginated logs with specification: {}, page: {}", specification, pageable);
        return eventLogRepository.findAll(specification, pageable);
    }

    @Override
    public List<LogsEntity> findAllEventLog(Specification<LogsEntity> specification) {
        log.info("[findAllEventLog] Retrieving all logs with specification: {}", specification);
        return eventLogRepository.findAll(specification);
    }

    @Override
    public LogsEntity getLogById(int id) {
        log.info("[getLogById] Retrieving log by LogID: {}", id);
        return eventLogRepository.findById(id).orElseThrow(() -> new NoSuchElementException("No Data Found By This Log Id : " + id));
    }

    @Override
    public List<LogsEntity> getLogByReqIdID(String reqId) {
        log.info("[getLogByReqIdID] Retrieving log by ReqID: {}", reqId);
        return eventLogRepository.findByReqId(reqId).orElseThrow(() -> new NoSuchElementException("No Data Found By This reqId : " + reqId));
    }

    @Override
    public LogsEntity getLogByReqId(String reqId, boolean isModified) {
        log.info("[getLogByReqIdID] Retrieving log by ReqID: {} {}", reqId, isModified);
        return eventLogRepository.findFirstByReqIdAndIsModified(reqId, isModified);
    }
}
