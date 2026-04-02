package com.wonderla.adapter.service;

import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.CancelBooking;
import org.springframework.http.ResponseEntity;

import java.util.Map;

public interface AdapterService {

    ResponseEntity<Map<String, Object>> transform(Map<String, BookingDetails> bookingDetails);

    ResponseEntity<?> postBookingDetailsToBookingEngineV1();

    ResponseEntity<Map<String, Object>> cancelBookingDetails(Map<String, CancelBooking> cancelBooking);
}
