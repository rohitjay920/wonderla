package com.wonderla.adapter.service.impl;

import com.wonderla.adapter.client.Client;
import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.CancelBooking;
import com.wonderla.adapter.service.AdapterService;
import com.wonderla.adapter.utils.EntityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdapterServiceImpl implements AdapterService {

    private final Client client;

    @Override
    public ResponseEntity<Map<String, Object>> transform(Map<String, BookingDetails> bookingDetails) {
        log.info("[transform]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        CompletableFuture.runAsync(() -> {
            log.info("[transform] Calling the External API ....");
            client.post(bookingDetails);

        });
        Map<String, Object> result = new HashMap<>();
        result.put("responseFromTarget", "Data Successfully Received");
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(result);
    }


    @Override
    public ResponseEntity<?> postBookingDetailsToBookingEngineV1() {
        return null;
    }

    @Override
    public ResponseEntity<Map<String, Object>> cancelBookingDetails(Map<String, CancelBooking> cancelBooking) {
        return null;
    }

}
