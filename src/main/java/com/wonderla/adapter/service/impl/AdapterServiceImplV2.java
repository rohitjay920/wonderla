package com.wonderla.adapter.service.impl;

import com.wonderla.adapter.client.ClientV2;
import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.CancelBooking;
import com.wonderla.adapter.data.dto.response.CommonResponse;
import com.wonderla.adapter.data.dto.response.ResponseFromTarget;
import com.wonderla.adapter.service.AdapterService;
import com.wonderla.adapter.utils.EntityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Primary
@Service("adapterServiceImplV2")
@RequiredArgsConstructor
@Slf4j
public class AdapterServiceImplV2 implements AdapterService {

    private final ClientV2 client;

    @Override
    public ResponseEntity<Map<String, Object>> transform(Map<String, BookingDetails> bookingDetails) {
        log.info("[transform]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        log.info("[transform] Calling the External API ....");
        ResponseFromTarget apiResponseWrapper = client.post(bookingDetails);
        CommonResponse response = CommonResponse.builder()
                .httpStatus(HttpStatus.valueOf(apiResponseWrapper.getStatusCode()))
                .statusCode(apiResponseWrapper.getStatusCode())
                .data(apiResponseWrapper)
                .build();
        Map<String, Object> result = new HashMap<>();
        result.put("responseFromTarget", response);
        return ResponseEntity
                .status(apiResponseWrapper.getStatusCode())
                .body(result);
    }

    @Override
    public ResponseEntity<?> postBookingDetailsToBookingEngineV1() {
        return null;
    }

    @Override
    public ResponseEntity<Map<String, Object>> cancelBookingDetails(Map<String, CancelBooking> cancelBooking) {
        log.info("[cancelBookingDetails] Cancel Booking Id : {}",EntityUtils.getCancelBookingId(cancelBooking));
        ResponseFromTarget apiResponseWrapper = client.cancelBookingRequest(cancelBooking);
        CommonResponse response = CommonResponse.builder()
                .httpStatus(HttpStatus.valueOf(apiResponseWrapper.getStatusCode()))
                .statusCode(apiResponseWrapper.getStatusCode())
                .data(apiResponseWrapper)
                .build();
        Map<String, Object> result = new HashMap<>();
        result.put("responseFromTarget", response);
        return ResponseEntity
                .status(apiResponseWrapper.getStatusCode())
                .body(result);
    }
}
