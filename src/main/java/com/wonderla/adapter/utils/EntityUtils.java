package com.wonderla.adapter.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.CancelBooking;
import com.wonderla.adapter.data.dto.PostObj;
import lombok.Data;
import lombok.experimental.UtilityClass;

import java.util.Map;
import java.util.Objects;

@Data
@UtilityClass
public class EntityUtils {

    private static final ObjectMapper objectMapper = new ObjectMapper();


    public Map<String, BookingDetails> parseRequestJson(String requestJson) {
        try {
            return objectMapper.readValue(requestJson, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error converting request JSON to map", e);
        }
    }

    public String toRequestJson(Map<String, BookingDetails> bookingDetailsMap) {
        try {
            return objectMapper.writeValueAsString(bookingDetailsMap);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error converting bookingDetailsMap to JSON", e);
        }
    }

    public String  toRequestCancelJson(Map<String,CancelBooking> cancelBookingMap){
        try {
            return objectMapper.writeValueAsString(cancelBookingMap);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error converting bookingDetailsMap to JSON", e);
        }
    }

    public Map<String, Object> parseResponseJson(String responseJson) {
        try {
            return objectMapper.readValue(responseJson, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error converting responseFromTarget JSON to map", e);
        }
    }

    public String toResponseJson(Map<String, ?> responseMap) {
        try {
            return objectMapper.writeValueAsString(responseMap);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error converting responseFromTarget map to JSON", e);
        }
    }

    public String getBookingId(Map<String, BookingDetails> bookingDetails) {
        return bookingDetails.values().stream()
                .map(BookingDetails::getPostObj)
                .filter(Objects::nonNull)
                .map(PostObj::getBookingId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }
    public String getCancelBookingId(Map<String, CancelBooking> cancelBookingMap) {
        return cancelBookingMap.values().stream()
                .map(CancelBooking::getBookingId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }
}
