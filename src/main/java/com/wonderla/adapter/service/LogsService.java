package com.wonderla.adapter.service;

import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.request.LogByFilterRequest;
import com.wonderla.adapter.data.dto.response.CommonResponse;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public interface LogsService {

    ResponseEntity<CommonResponse> save(Map<String, BookingDetails> bookingDetails);

    ResponseEntity<CommonResponse> getAllLogsBasedOnFilter(LogByFilterRequest logByFilterRequest, int pageNo, int pageSize);

    ResponseEntity<CommonResponse> syncData();

    ResponseEntity<CommonResponse> getByLogID(int id);

    ResponseEntity<CommonResponse> getByReqIdID(String reqId);
}
