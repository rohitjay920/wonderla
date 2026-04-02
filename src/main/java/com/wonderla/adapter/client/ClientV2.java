package com.wonderla.adapter.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wonderla.adapter.data.dao.LogsDao;
import com.wonderla.adapter.data.db.enums.RequestType;
import com.wonderla.adapter.data.db.model.LogsEntity;
import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.CancelBooking;
import com.wonderla.adapter.data.dto.PostObj;
import com.wonderla.adapter.data.dto.SelectedCategory;
import com.wonderla.adapter.data.dto.response.ResponseFromTarget;
import com.wonderla.adapter.utils.EntityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClientV2 {

    private final WebClient webClient;
    private final Environment environment;
    private final LogsDao logsDao;
    private final ObjectMapper objectMapper;
    private String cachedAccessToken = null;

    private ResponseFromTarget sendToClient(Map<String, BookingDetails> bookingDetails) {
        log.info("[sendToClient] bookingId: {}", EntityUtils.getBookingId(bookingDetails));
        String token = getValidAccessToken();
        log.info("[sendToClient] token: {}", token);
        return webClient.post()
                .uri(environment.getProperty("api.url"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(bookingDetails)
                .exchangeToMono(clientResponse -> {
                    HttpStatusCode status = clientResponse.statusCode();
                    log.info("[sendToClient] HTTP Status Code: {}", status.value());
                    return clientResponse.bodyToMono(String.class)
                            .map(body -> {
                                log.info("[sendToClient] Raw responseFromTarget body: {}", body);
                                if (body.trim().startsWith("<!DOCTYPE html") || body.trim().startsWith("<html")) {
                                    log.error("[sendToClient] Received HTML error page, status: {}", status.value());
                                    return new ResponseFromTarget(
                                            -1,
                                            "FAILURE",
                                            null,
                                            status.value(),
                                            environment.getProperty("api.target"),
                                            "HTML Error Page: " + body
                                    );
                                }
                                try {
                                    ObjectMapper mapper = new ObjectMapper();
                                    ResponseFromTarget response = mapper.readValue(body, ResponseFromTarget.class);
                                    response.setStatusCode(status.value());
                                    response.setTargetName(environment.getProperty("api.target"));
                                    return response;

                                } catch (Exception e) {
                                    log.error("[sendToClient] Failed to parse responseFromTarget", e);
                                    return new ResponseFromTarget(
                                            -1,
                                            "FAILURE",
                                            null,
                                            status.value(),
                                            environment.getProperty("api.target"),
                                            "Invalid JSON Response: " + e.getMessage()
                                    );
                                }
                            });
                })
                .block();
    }

    public ResponseFromTarget post(Map<String, BookingDetails> bookingDetails) {
        Map<String, BookingDetails> duplicate = null;
        try {
            duplicate = objectMapper.readValue(
                    objectMapper.writeValueAsString(bookingDetails),
                    new TypeReference<Map<String, BookingDetails>>() {
                    }
            );
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        String bookingId = EntityUtils.getBookingId(bookingDetails);
        log.info("[post]  bookingId : {}", bookingId);
        LogsEntity logByReqId = logsDao.getLogByReqId(bookingId, false);
        if (Objects.nonNull(logByReqId)) {
            logByReqId.setRequestJson(EntityUtils.toRequestJson(bookingDetails));
            LogsEntity logsEntity = logsDao.save(logByReqId);
            log.info("[post] saved logEntity Object {}", logsEntity);
        }
        boolean bookingModified = isBookingModified(bookingDetails);
        int maxAttempts = Integer.parseInt(environment.getProperty("api.max-retry-count"));
        validateBookingModificationStatus(bookingModified, bookingId, maxAttempts);
        LogsEntity logsEntity = new LogsEntity();
        logsEntity.setRequestJson(EntityUtils.toRequestJson(bookingDetails));
        logsEntity.setSource(environment.getProperty("api.source"));
        logsEntity.setTarget(environment.getProperty("api.target"));
        logsEntity.setReqId(bookingId);
        if (bookingModified)
            logsEntity.setRequestType(RequestType.MODIFIED);
        else
            logsEntity.setRequestType(RequestType.BOOKING);
        logsEntity.setModified(bookingModified);
        Map<String, BookingDetails> details = removeDuplicate(duplicate);
        if (Objects.equals(bookingDetails, details))
            logsEntity.setModifiedRequestJson(null);
        else
            logsEntity.setModifiedRequestJson(EntityUtils.toRequestJson(details));
        logsEntity = logsDao.save(logsEntity);
        long start = System.currentTimeMillis();
        log.info("[post] Calling attemptSendToClient()");
        return attemptSendToClient(details, maxAttempts, logsEntity, start);
    }

    private Map<String, BookingDetails> removeDuplicate(Map<String, BookingDetails> bookingDetails) {
        log.info("[removeDuplicate]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        AtomicInteger count = new AtomicInteger(1);
        Collection<SelectedCategory> merged = bookingDetails.values().stream()
                .filter(b -> Objects.nonNull(b.getSelectedCatgObj()))
                .flatMap(b -> b.getSelectedCatgObj().values().stream())
                .collect(Collectors.toMap(
                        sc -> buildGroupingKey(sc),
                        sc -> sc,
                        (sc1, sc2) -> {
                            sc1.setBase_rate((int) Math.floor(sc1.getBase_rate()));
                            sc1.setQty(sc1.getQty() + sc2.getQty());
                            sc1.setItem_net_amount(sc1.getItem_net_amount() + sc2.getItem_net_amount());
                            return sc1;
                        }
                )).values();
        log.info("[removeDuplicate] SelectedCategory Object  : {}", merged);
        Map<String, SelectedCategory> newInnerMap = new LinkedHashMap<>();
        merged.forEach(sc -> newInnerMap.put(String.valueOf(count.getAndIncrement()), sc));
        Iterator<BookingDetails> iterator = bookingDetails.values().iterator();
        if (iterator.hasNext()) {
            BookingDetails first = iterator.next();
            first.setSelectedCatgObj(newInnerMap);
        }
        while (iterator.hasNext()) {
            iterator.next().setSelectedCatgObj(new LinkedHashMap<>());
        }
        log.info("[removeDuplicate] Updated BookingDetails Object  : {}", bookingDetails);
        return bookingDetails;
    }

    private String buildGroupingKey(SelectedCategory sc) {
        int baseRateInt = (int) Math.floor(sc.getBase_rate());
        return sc.getProductID() + "-" + sc.getBatchVariantID() + "-" + baseRateInt + "-" + sc.getChildBatchVariant();
    }

    public void dataSync(LogsEntity logsEntity) {
        int maxAttempts = Integer.parseInt(environment.getProperty("api.max-retry-count"));
        long start = System.currentTimeMillis();
        log.info("[dataSync] Calling attemptSendToClient()");
        Map<String, BookingDetails> bookingDetails = EntityUtils.parseRequestJson(logsEntity.getRequestJson());
        logsEntity.setErrorResponse(null);
        attemptSendToClient(bookingDetails, maxAttempts, logsEntity, start);
    }

    public void fallback(Map<String, BookingDetails> bookingDetails, Throwable t) {
        log.info("[fallback] booking id is : {}", EntityUtils.getBookingId(bookingDetails));
        log.error("[fallback] Fallback triggered due to: {}", t.getMessage());
    }

    private ResponseFromTarget attemptSendToClient(Map<String, BookingDetails> bookingDetails, int maxAttempts, LogsEntity logsEntity, long start) {
        log.info("[attemptSendToClient]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        int attempt = 0;
        boolean success = false;
        ResponseFromTarget response = null;
        while (attempt < maxAttempts && !success) {
            attempt++;
            try {
                if (Objects.nonNull(logsEntity.getRetryCount()))
                    logsEntity.setRetryRequestTime(LocalDateTime.now());
                response = handleSuccessfulAttempt(bookingDetails, logsEntity, start, attempt);
                success = true;
            } catch (Exception ex) {
                response = handleFailedAttempt(bookingDetails, logsEntity, ex, attempt, maxAttempts, start);
            }
        }
        return response;
    }

    private ResponseFromTarget handleSuccessfulAttempt(Map<String, BookingDetails> bookingDetails, LogsEntity logsEntity, long start, int attempt) {
        log.info("[handleSuccessfulAttempt] Attempt number: {}", attempt);
        ResponseFromTarget response = sendToClient(bookingDetails);
        log.info("[handleSuccessfulAttempt] Response: {}", response);
        logsEntity.setDurationInMS(System.currentTimeMillis() - start);
        logsEntity.setStatusCode(response.getStatusCode());
        logsEntity.setSync(false);
        if (Objects.nonNull(logsEntity.getRetryCount()))
            logsEntity.setRetryResponseTime(LocalDateTime.now());
        if (Objects.isNull(response.getErrorMessage())) {
            if (Objects.equals(response.getError_code(), -1)) {
                logsEntity.setErrorResponse((String) response.getData());
                logsEntity.setSync(true);
                logsEntity.setRetryCount(
                        Objects.isNull(logsEntity.getRetryCount()) ? 1 : logsEntity.getRetryCount() + 1
                );
            } else {
                logsEntity.setResponseJson((String) response.getData());
            }
            logsEntity.setErrorCode(response.getError_code());
        } else
            logsEntity.setSync(true);
        if (Objects.nonNull(response.getErrorMessage()))
            logsEntity.setErrorResponse(response.getErrorMessage());
        logsEntity.setResponseTime(LocalDateTime.now());
        logsDao.saveSuccessResponse(logsEntity);
        return response;
    }

    private ResponseFromTarget handleFailedAttempt(
            Map<String, BookingDetails> bookingDetails,
            LogsEntity logsEntity,
            Exception ex,
            int attempt,
            int maxAttempts,
            long start
    ) {
        String bookingId = EntityUtils.getBookingId(bookingDetails);
        log.error("[handleFailedAttempt] Attempt {} failed for bookingId {} due to: {}", attempt, bookingId, ex.getMessage(), ex);

        if (Objects.nonNull(logsEntity.getRetryCount()) && logsEntity.getRetryCount() >= 1) {
            logsEntity.setRetryRequestTime(LocalDateTime.now());
        }

        reTry(attempt, maxAttempts, bookingDetails, ex);
        if (attempt == maxAttempts) {
            logsEntity.setErrorResponse(ex.getMessage());
            logsEntity.setDurationInMS(System.currentTimeMillis() - start);
            logsEntity.setSync(true);
            logsEntity.setRetryCount(
                    Objects.isNull(logsEntity.getRetryCount()) ? 1 : logsEntity.getRetryCount() + 1
            );

            if (logsEntity.getRetryCount() == 1) {
                logsEntity.setResponseTime(LocalDateTime.now());
            } else {
                logsEntity.setRetryResponseTime(LocalDateTime.now());
            }

            logsDao.saveErrorResponse(logsEntity);
        }
        int statusCode = resolveStatusCode(ex);
        String target = resolveTargetFromException(ex);

        return new ResponseFromTarget(
                -1,
                "FAILURE",
                null,
                statusCode,
                target,
                ex.getMessage()
        );
    }

    private int resolveStatusCode(Exception ex) {
        if (ex instanceof javax.net.ssl.SSLHandshakeException) {
            return 495;
        } else if (ex instanceof org.springframework.web.reactive.function.client.WebClientResponseException wex) {
            return wex.getRawStatusCode();
        } else if (ex instanceof java.net.SocketTimeoutException) {
            return 408;
        } else if (ex instanceof java.net.UnknownHostException) {
            return 502;
        }
        return 504;
    }

    private String resolveTargetFromException(Exception ex) {
        if (ex instanceof javax.net.ssl.SSLHandshakeException) {
            return "SSL_HANDSHAKE_FAILED";
        } else if (ex instanceof java.net.UnknownHostException) {
            return "DNS_LOOKUP_FAILED";
        } else if (ex instanceof java.net.SocketTimeoutException) {
            return "TIMEOUT";
        }
        return environment.getProperty("api.target", "UNKNOWN_TARGET");
    }

    private void reTry(int attempt, int maxAttempts, Map<String, BookingDetails> bookingDetails, Exception ex) {
        log.info("[reTry]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        if (attempt >= maxAttempts) {
            log.error("[reTry] Max retry attempts reached. Triggering fallback.");
            fallback(bookingDetails, ex);
        } else {
            try {
                Thread.sleep(Long.parseLong(environment.getProperty("api.wait-duration-millseconds")));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private String fetchAccessToken() {
        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .scheme("https")
                        .host(environment.getProperty("api.host"))
                        .path(environment.getProperty("api.tharak-login-path"))
                        .queryParam("username", environment.getProperty("api.username"))
                        .queryParam("password", environment.getProperty("api.password"))
                        .build())
                .header("Content-Type", "application/json")
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }

    private String getValidAccessToken() {
        if (cachedAccessToken == null || isTokenExpired(cachedAccessToken)) {
            cachedAccessToken = fetchAccessToken();
        }
        String token = null;
        try {
            token = objectMapper.readTree(cachedAccessToken).get("token").asText();
        } catch (JsonProcessingException e) {
            log.info("[getValidAccessToken] Unable to Process the Token {}", cachedAccessToken);
        }
        return token;
    }

    private boolean isTokenExpired(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) return true;
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]));
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> payload = mapper.readValue(payloadJson, Map.class);
            if (payload.containsKey("exp")) {
                long exp = ((Number) payload.get("exp")).longValue();
                long currentEpochSec = System.currentTimeMillis() / 1000;
                return currentEpochSec >= exp;
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return true;
        }
    }

    private boolean isBookingModified(Map<String, BookingDetails> bookingDetails) {
        return bookingDetails.values().stream()
                .map(BookingDetails::getPostObj)
                .filter(Objects::nonNull)
                .map(PostObj::getModification_status)
                .filter(Objects::nonNull)
                .anyMatch(status -> "MODIFIED".equalsIgnoreCase(status) || "PARTIAlLY_MODIFIED".equalsIgnoreCase(status));
    }

    private void validateBookingModificationStatus(boolean bookingModified, String bookingId, int maxAttempts) {
        if (bookingModified) {
            List<LogsEntity> logByReqIdID = logsDao.getLogByReqIdID(bookingId);
            List<LogsEntity> logsEntityStream = logByReqIdID.stream()
                    .filter(logsEntity -> Objects.isNull(logsEntity.getStatusCode()) || !(logsEntity.getStatusCode() == 200 || logsEntity.getStatusCode() == 201) || logsEntity.getErrorCode() == -1)
                    .toList();
            log.info("[validateBookingModificationStatus] Booking Details: {}", logsEntityStream);
            for (LogsEntity logsEntity : logsEntityStream) {
                log.info("[validateBookingModificationStatus] Found unsynced original booking with ID: {}. Attempting sync...", logsEntity.getId());
                attemptSendToClient(EntityUtils.parseRequestJson(logsEntity.getRequestJson()), maxAttempts, logsEntity, System.currentTimeMillis());
            }
        }
    }

    private ResponseFromTarget sendCancelBookingRequestToClient(Map<String, CancelBooking> bookingDetails) {
        log.info("[sendCancelBookingRequestToClient] bookingId: {}", EntityUtils.getCancelBookingId(bookingDetails));
        String token = getValidAccessToken();
        log.info("[sendCancelBookingRequestToClient] token: {}", token);
        return webClient.post()
                .uri(environment.getProperty("api.cancel-url"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(bookingDetails)
                .exchangeToMono(clientResponse -> {
                    HttpStatusCode status = clientResponse.statusCode();
                    log.info("[sendCancelBookingRequestToClient] HTTP Status Code: {}", status.value());
                    return clientResponse.bodyToMono(String.class)
                            .map(body -> {
                                log.info("[sendCancelBookingRequestToClient] Raw responseFromTarget body: {}", body);
                                if (body.trim().startsWith("<!DOCTYPE html") || body.trim().startsWith("<html")) {
                                    log.error("[sendCancelBookingRequestToClient] Received HTML error page, status: {}", status.value());
                                    return new ResponseFromTarget(
                                            -1,
                                            "FAILURE",
                                            null,
                                            status.value(),
                                            environment.getProperty("api.target"),
                                            "HTML Error Page: " + body
                                    );
                                }
                                try {
                                    ObjectMapper mapper = new ObjectMapper();
                                    ResponseFromTarget response = mapper.readValue(body, ResponseFromTarget.class);
                                    response.setStatusCode(status.value());
                                    response.setTargetName(environment.getProperty("api.target"));
                                    return response;

                                } catch (Exception e) {
                                    log.error("[sendCancelBookingRequestToClient] Failed to parse responseFromTarget", e);
                                    return new ResponseFromTarget(
                                            -1,
                                            "FAILURE",
                                            null,
                                            status.value(),
                                            environment.getProperty("api.target"),
                                            "Invalid JSON Response: " + e.getMessage()
                                    );
                                }
                            });
                })
                .block();
    }

    public ResponseFromTarget cancelBookingRequest(Map<String, CancelBooking> cancelBooking) {
        String bookingId = EntityUtils.getCancelBookingId(cancelBooking);
        log.info("[cancelBookingRequest]  bookingId : {}", bookingId);
        int maxAttempts = Integer.parseInt(environment.getProperty("api.max-retry-count"));
        validateBookingModificationStatus(true, bookingId, maxAttempts);
        LogsEntity logsEntity = new LogsEntity();
        logsEntity.setRequestJson(EntityUtils.toRequestCancelJson(cancelBooking));
        logsEntity.setSource(environment.getProperty("api.source"));
        logsEntity.setTarget(environment.getProperty("api.target"));
        logsEntity.setReqId(bookingId);
        logsEntity.setRequestType(RequestType.CANCELLED);
        logsEntity = logsDao.save(logsEntity);
        long start = System.currentTimeMillis();
        return attemptCancelRequestToClient(cancelBooking, maxAttempts, logsEntity, start);
    }

    private ResponseFromTarget attemptCancelRequestToClient(Map<String, CancelBooking> cancelBooking, int maxAttempts, LogsEntity logsEntity, long start) {
        log.info("[attemptCancelRequestToClient]  bookingId : {}", EntityUtils.getCancelBookingId(cancelBooking));
        int attempt = 0;
        boolean success = false;
        ResponseFromTarget response = null;
        while (attempt < maxAttempts && !success) {
            attempt++;
            try {
                if (Objects.nonNull(logsEntity.getRetryCount()))
                    logsEntity.setRetryRequestTime(LocalDateTime.now());
                response = handleSuccessfulAttemptForCancelRequest(cancelBooking, logsEntity, start, attempt);
                success = true;
            } catch (Exception ex) {
                response = handleFailedAttemptForCancelRequest(cancelBooking, logsEntity, ex, attempt, maxAttempts, start);
            }
        }
        return response;
    }

    private ResponseFromTarget handleFailedAttemptForCancelRequest(Map<String, CancelBooking> cancelBooking, LogsEntity logsEntity, Exception ex, int attempt, int maxAttempts, long start) {
        String bookingId = EntityUtils.getCancelBookingId(cancelBooking);
        log.error("[handleFailedAttempt] Attempt {} failed for bookingId {} due to: {}", attempt, bookingId, ex.getMessage(), ex);

        if (Objects.nonNull(logsEntity.getRetryCount()) && logsEntity.getRetryCount() >= 1) {
            logsEntity.setRetryRequestTime(LocalDateTime.now());
        }

        reTryForCancelRequest(attempt, maxAttempts, cancelBooking, ex);
        if (attempt == maxAttempts) {
            logsEntity.setErrorResponse(ex.getMessage());
            logsEntity.setDurationInMS(System.currentTimeMillis() - start);
            logsEntity.setSync(true);
            logsEntity.setRetryCount(
                    Objects.isNull(logsEntity.getRetryCount()) ? 1 : logsEntity.getRetryCount() + 1
            );

            if (logsEntity.getRetryCount() == 1) {
                logsEntity.setResponseTime(LocalDateTime.now());
            } else {
                logsEntity.setRetryResponseTime(LocalDateTime.now());
            }

            logsDao.saveErrorResponse(logsEntity);
        }
        int statusCode = resolveStatusCode(ex);
        String target = resolveTargetFromException(ex);

        return new ResponseFromTarget(
                -1,
                "FAILURE",
                null,
                statusCode,
                target,
                ex.getMessage()
        );
    }

    private ResponseFromTarget handleSuccessfulAttemptForCancelRequest(Map<String, CancelBooking> cancelBooking, LogsEntity logsEntity, long start, int attempt) {
        log.info("[handleSuccessfulAttemptForCancelRequest] Attempt number: {}", attempt);
        ResponseFromTarget response = sendCancelBookingRequestToClient(cancelBooking);
        log.info("[handleSuccessfulAttemptForCancelRequest] Response: {}", response);
        logsEntity.setDurationInMS(System.currentTimeMillis() - start);
        logsEntity.setStatusCode(response.getStatusCode());
        logsEntity.setSync(false);
        if (Objects.nonNull(logsEntity.getRetryCount()))
            logsEntity.setRetryResponseTime(LocalDateTime.now());
        if (Objects.isNull(response.getErrorMessage())) {
            if (Objects.equals(response.getError_code(), -1)) {
                logsEntity.setErrorResponse((String) response.getData());
                logsEntity.setSync(true);
                logsEntity.setRetryCount(
                        Objects.isNull(logsEntity.getRetryCount()) ? 1 : logsEntity.getRetryCount() + 1
                );
            } else {
                logsEntity.setResponseJson((String) response.getData());
            }
            logsEntity.setErrorCode(response.getError_code());
        }
        if (Objects.nonNull(response.getErrorMessage()))
            logsEntity.setErrorResponse(response.getErrorMessage());
        logsEntity.setResponseTime(LocalDateTime.now());
        logsDao.saveSuccessResponse(logsEntity);
        return response;
    }

    private void reTryForCancelRequest(int attempt, int maxAttempts, Map<String, CancelBooking> bookingDetails, Exception ex) {
        log.info("[reTryForCancelRequest]  bookingId : {}", EntityUtils.getCancelBookingId(bookingDetails));
        if (attempt >= maxAttempts) {
            log.error("[reTryForCancelRequest] Max retry attempts reached. Triggering fallback.");
            fallbackForCancelRequest(bookingDetails, ex);
        } else {
            try {
                Thread.sleep(Long.parseLong(environment.getProperty("api.wait-duration-millseconds")));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void fallbackForCancelRequest(Map<String, CancelBooking> bookingDetails, Throwable t) {
        log.info("[fallbackForCancelRequest] booking id is : {}", EntityUtils.getCancelBookingId(bookingDetails));
        log.error("[fallbackForCancelRequest] Fallback triggered due to: {}", t.getMessage());
    }

}
