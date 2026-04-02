package com.wonderla.adapter.service.impl;

import com.wonderla.adapter.client.Client;
import com.wonderla.adapter.data.dao.LogsDao;
import com.wonderla.adapter.data.db.model.LogsEntity;
import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.request.LogByFilterRequest;
import com.wonderla.adapter.data.dto.response.CommonResponse;
import com.wonderla.adapter.data.dto.response.LogDtoResponse;
import com.wonderla.adapter.service.LogsService;
import com.wonderla.adapter.utils.EntityUtils;
import com.wonderla.adapter.utils.ResponseUtil;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.core.env.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LogsServiceImpl implements LogsService {

    private final LogsDao logsDao;
    private final Environment environment;
    private final Client client;
    private final ModelMapper modelMapper;


    @Override
    public ResponseEntity<CommonResponse> save(Map<String, BookingDetails> bookingDetails) {
        log.info("[save] Saving booking details: {}", bookingDetails.keySet());
        LogsEntity logsEntity = new LogsEntity();
        logsEntity.setRequestJson(EntityUtils.toRequestJson(bookingDetails));
        logsEntity.setSource(environment.getProperty("api.source"));
        logsEntity.setTarget(environment.getProperty("api.target"));
        LogsEntity saved = logsDao.save(logsEntity);
        log.info("[save] Log saved with ID: {}", saved.getId());
        return ResponseUtil.getCreatedResponse(saved);
    }

    @Override
    public ResponseEntity<CommonResponse> getAllLogsBasedOnFilter(LogByFilterRequest logByFilterRequest, int pageNo, int pageSize) {
        log.info("[getAllLogsBasedOnFilter] Request: {}", logByFilterRequest);
        if (logByFilterRequest == null) {
            Pageable pageable = PageRequest.of(pageNo, pageSize, Sort.by("requestTime").descending());
            Page<LogsEntity> allLogs = logsDao.findAll(null, pageable);

            return buildResponseFromLogs(allLogs);
        }
        LocalDateTime start = parseDateTime(logByFilterRequest.getStartDate(), true);
        LocalDateTime end = parseDateTime(logByFilterRequest.getEndDate(), false);
        Sort sortOrder =
                (Objects.nonNull(logByFilterRequest.getSort()) && logByFilterRequest.getSort().equalsIgnoreCase("DESC"))
                        ? Sort.by("requestTime").descending()
                        : Sort.by("requestTime").ascending();
        Pageable pageable = PageRequest.of(pageNo, pageSize, sortOrder);
        Boolean isStatusNull = logByFilterRequest.getIsStatusIsNull();
        Boolean isResponseJsonNull = logByFilterRequest.getIsResponseJsonIsNull();
        Boolean isErrorResponse = logByFilterRequest.getIsErrorResponse();
        String reqId = logByFilterRequest.getReqId();
        Integer errorCode = logByFilterRequest.getErrorCode();
//        Page<LogsEntity> eventLogs = logsDao.findAll(getFilteredEvents(logByFilterRequest.getIsStatusIsNull(), logByFilterRequest.getIsResponseJsonIsNull(), logByFilterRequest.getIsErrorResponse(), start, end, logByFilterRequest.getReqId(), logByFilterRequest.getErrorCode()), pageable);
        Page<LogsEntity> eventLogs = logsDao.findAll(
                getFilteredEvents(
                        isStatusNull,
                        isResponseJsonNull,
                        isErrorResponse,
                        start,
                        end,
                        reqId,
                        errorCode
                ),
                pageable
        );
        log.info("[getAllLogsBasedOnFilter] Fetched {} logs", eventLogs.getContent().size());
        List<LogDtoResponse> modifiedList = new ArrayList<>();
        List<LogDtoResponse> unModifiedList = new ArrayList<>();
        for (LogsEntity entity : eventLogs.getContent()) {
            LogDtoResponse dto = modelMapper.map(entity, LogDtoResponse.class);
            if (entity.isModified()) {
                modifiedList.add(dto);
            } else {
                unModifiedList.add(dto);
            }
        }
        Map<String, Object> responseMap = new HashMap<>();
        responseMap.put("modified", modifiedList);
        responseMap.put("unModified", unModifiedList);
        responseMap.put("totalElements", eventLogs.getTotalElements());
        responseMap.put("totalPages", eventLogs.getTotalPages());
        responseMap.put("currentPage", eventLogs.getNumber());
        return ResponseUtil.getOkResponse(responseMap);
    }

    @Override
    public ResponseEntity<CommonResponse> syncData() {
        log.info("[syncData] Initiating data sync for failed records.");
        List<LogsEntity> allLogs = logsDao.findAllEventLog(getFailedSyncedEventsSpec());
        if (allLogs.isEmpty()) {
            log.info("[syncData] No records found to sync.");
            return ResponseUtil.getOkResponse("No records found to sync");
        }
        List<LogsEntity> bookingList = new ArrayList<>();
        List<LogsEntity> modificationList = new ArrayList<>();
        for (LogsEntity entity : allLogs) {
            if (entity.isModified()) {
                modificationList.add(entity);
            } else {
                bookingList.add(entity);
            }
        }
        log.info("[syncData] Booking records to sync: {}", bookingList.size());
        log.info("[syncData] Modification records to sync: {}", modificationList.size());
        bookingList.forEach(logsEntity -> {
            log.debug("[syncData] Syncing record with ID: {}", logsEntity.getId());
            client.dataSync(logsEntity);
        });
        List<LogsEntity> remainingFailedLogs = logsDao.findAllEventLog(getFailedSyncedEventsSpec());
        Set<Integer> failedIds = remainingFailedLogs.stream()
                .map(LogsEntity::getId)
                .collect(Collectors.toSet());
        log.info("[syncData] Booking sync failed for {} records", failedIds.size());
        List<LogsEntity> successfullySyncedBookings = bookingList.stream()
                .filter(log -> !failedIds.contains(log.getId()))
                .toList();

        Set<String> successfullySyncedReqIds = successfullySyncedBookings.stream()
                .map(LogsEntity::getReqId)
                .collect(Collectors.toSet());
        log.info("[syncData] Booking records successfully synced: {}", successfullySyncedBookings.size());
        modificationList.stream()
                .filter(mod -> successfullySyncedReqIds.contains(mod.getReqId()))
                .forEach(modLog -> {
                    log.debug("[syncData] Syncing modified record with ID: {}", modLog.getId());
                    client.dataSync(modLog);
                });
        List<LogsEntity> checkAllLogs = logsDao.findAllEventLog(getFailedSyncedEventsSpec());
        if (checkAllLogs.isEmpty()) {
            log.info("[syncData] Successfully synced {} records.", allLogs.size());
            return ResponseUtil.getOkResponse("Data synced successfully for " + allLogs.size() + " records");
        }
        String errors = checkAllLogs.stream()
                .filter(e -> e.getErrorResponse() != null)
                .map(e -> "ID " + e.getId() + " ➡ " + e.getErrorResponse())
                .collect(Collectors.joining(" | "));
        log.warn("[syncData] Some records failed to sync: {}", errors);
        return ResponseUtil.getBadRequestResponse(errors);
    }

    @Override
    public ResponseEntity<CommonResponse> getByLogID(int id) {
        log.info("[getByLogID] Fetching log by ID: {}", id);
        LogsEntity byId = logsDao.getLogById(id);
        log.info("[getByLogID] Found log: {}", byId);
        return ResponseUtil.getOkResponse(modelMapper.map(byId, LogDtoResponse.class));
    }

    @Override
    public ResponseEntity<CommonResponse> getByReqIdID(String reqId) {
        log.info("[getByReqIdID] Fetching log by reqId: {}", reqId);
        List<LogsEntity> logsEntity = logsDao.getLogByReqIdID(reqId);
        log.info("[getByReqIdID] Found log: {}", logsEntity);
        List<LogDtoResponse> modifiedList = new ArrayList<>();
        List<LogDtoResponse> unModifiedList = new ArrayList<>();

        for (LogsEntity entity : logsEntity) {
            LogDtoResponse dto = modelMapper.map(entity, LogDtoResponse.class);

            if (entity.isModified()) {
                modifiedList.add(dto);
            } else {
                unModifiedList.add(dto);
            }
        }
        Map<String, List<LogDtoResponse>> responseMap = new HashMap<>();
        responseMap.put("modified", modifiedList);
        responseMap.put("unModified", unModifiedList);

        return ResponseUtil.getOkResponse(responseMap);
    }

    private Specification<LogsEntity> getFilteredEvents(Boolean isStatusIsNull,
                                                        Boolean isResponseJsonIsNull,
                                                        Boolean isErrorResponse, LocalDateTime startDateTime, LocalDateTime endDateTime, String reqId, Integer errorCode) {
        log.debug("[getFilteredEvents] isStatusIsNull={}, isResponseJsonIsNull={}, isErrorResponse={}, startDateTime={}, endDateTime={}",
                isStatusIsNull, isResponseJsonIsNull, isErrorResponse, startDateTime, endDateTime);
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (Boolean.TRUE.equals(isStatusIsNull)) {
                predicates.add(criteriaBuilder.isNull(root.get("statusCode")));
            } else if (Boolean.FALSE.equals(isStatusIsNull)) {
                predicates.add(criteriaBuilder.isNotNull(root.get("statusCode")));
            }
            if (Boolean.TRUE.equals(isResponseJsonIsNull)) {
                predicates.add(criteriaBuilder.isNull(root.get("responseJson")));
            } else if (Boolean.FALSE.equals(isResponseJsonIsNull)) {
                predicates.add(criteriaBuilder.isNotNull(root.get("responseJson")));
            }
            if (Boolean.TRUE.equals(isErrorResponse)) {
                predicates.add(criteriaBuilder.isNotNull(root.get("errorResponse")));
            } else if (Boolean.FALSE.equals(isErrorResponse)) {
                predicates.add(criteriaBuilder.isNull(root.get("errorResponse")));
            }
            if (Objects.nonNull(startDateTime) && Objects.nonNull(endDateTime)) {
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.between(root.get("requestTime"), startDateTime, endDateTime),
                        criteriaBuilder.between(root.get("retryRequestTime"), startDateTime, endDateTime)
                ));
            } else if (Objects.nonNull(startDateTime)) {
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.greaterThanOrEqualTo(root.get("requestTime"), startDateTime),
                        criteriaBuilder.greaterThanOrEqualTo(root.get("retryRequestTime"), startDateTime)
                ));
            } else if (Objects.nonNull(endDateTime)) {
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.lessThanOrEqualTo(root.get("requestTime"), endDateTime),
                        criteriaBuilder.lessThanOrEqualTo(root.get("retryRequestTime"), endDateTime)
                ));
            }
            if (Objects.nonNull(reqId) && !reqId.isEmpty()) {
                predicates.add(criteriaBuilder.equal(root.get("reqId"), reqId));
            }
            if (Objects.nonNull(errorCode)) {
                predicates.add(criteriaBuilder.equal(root.get("errorCode"), errorCode));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private LocalDateTime parseDateTime(String input, boolean isStart) {
        if (Objects.isNull(input) || input.isBlank()) return null;
        try {
            LocalDateTime result;
            if (input.contains("T")) {
                result = LocalDateTime.parse(input);
            } else {
                result = isStart
                        ? LocalDate.parse(input).atStartOfDay()
                        : LocalDate.parse(input).atTime(LocalTime.MAX);
            }
            log.debug("[parseDateTime] Parsed date: {}", result);
            return result;
        } catch (Exception e) {
            log.error("[parseDateTime] Failed to parse input '{}': {}", input, e.getMessage());
            return null;
        }
    }

    private Specification<LogsEntity> getFailedSyncedEventsSpec() {
        log.debug("[getFailedSyncedEventsSpec] Building criteria for unsynced records.");
        return (root, query, cb) -> {
            Predicate statusNot200 = cb.notEqual(root.get("statusCode"), 200);
            Predicate statusNot201 = cb.notEqual(root.get("statusCode"), 201);
            Predicate statusNot200And201 = cb.and(statusNot200, statusNot201);
            Predicate statusIsNull = cb.isNull(root.get("statusCode"));
            Predicate statusCondition = cb.or(statusNot200And201, statusIsNull);
            Predicate errorCodeIsNegativeOne = cb.equal(root.get("errorCode"), -1);
            Predicate failedCondition = cb.or(errorCodeIsNegativeOne, statusCondition);
            Predicate isSyncTrue = cb.isTrue(root.get("isSync"));
            return cb.and(isSyncTrue, failedCondition);
        };


    }

    private ResponseEntity<CommonResponse> buildResponseFromLogs(Page<LogsEntity> eventLogs) {
        log.info("[getAllLogsBasedOnFilter] Fetched {} logs", eventLogs.getContent().size());

        List<LogDtoResponse> modifiedList = new ArrayList<>();
        List<LogDtoResponse> unModifiedList = new ArrayList<>();

        for (LogsEntity entity : eventLogs.getContent()) {
            LogDtoResponse dto = modelMapper.map(entity, LogDtoResponse.class);
            if (entity.isModified()) {
                modifiedList.add(dto);
            } else {
                unModifiedList.add(dto);
            }
        }

        Map<String, Object> responseMap = new HashMap<>();
        responseMap.put("modified", modifiedList);
        responseMap.put("unModified", unModifiedList);
        responseMap.put("totalElements", eventLogs.getTotalElements());
        responseMap.put("totalPages", eventLogs.getTotalPages());
        responseMap.put("currentPage", eventLogs.getNumber());

        return ResponseUtil.getOkResponse(responseMap);
    }

}
