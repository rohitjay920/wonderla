package com.wonderla.adapter.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wonderla.adapter.data.dao.LogsDao;
import com.wonderla.adapter.data.db.model.LogsEntity;
import com.wonderla.adapter.data.dto.BookingDetails;
import com.wonderla.adapter.data.dto.PostObj;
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
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class Client {

    private final WebClient webClient;
    private final Environment environment;
    private final LogsDao logsDao;
    private final ObjectMapper objectMapper;
    private String cachedAccessToken = null;

    public void post(Map<String, BookingDetails> bookingDetails) {
        boolean bookingModified = isBookingModified(bookingDetails);
        String bookingId = EntityUtils.getBookingId(bookingDetails);
        int maxAttempts = Integer.parseInt(environment.getProperty("api.max-retry-count"));
        validateBookingModificationStatus(bookingModified, bookingId, maxAttempts, bookingDetails);
        log.info("[post]  bookingId : {}", bookingId);
        LogsEntity logsEntity = new LogsEntity();
        logsEntity.setRequestJson(EntityUtils.toRequestJson(bookingDetails));
        logsEntity.setSource(environment.getProperty("api.source"));
        logsEntity.setTarget(environment.getProperty("api.target"));
        logsEntity.setReqId(EntityUtils.getBookingId(bookingDetails));
        logsEntity.setModified(bookingModified);
        logsEntity = logsDao.save(logsEntity);
        long start = System.currentTimeMillis();
        Client.log.info("[post] Calling attemptSendToClient()");
        attemptSendToClient(bookingDetails, maxAttempts, logsEntity, start);
    }

    public void dataSync(LogsEntity logsEntity) {
        int maxAttempts = Integer.parseInt(environment.getProperty("api.max-retry-count"));
        long start = System.currentTimeMillis();
        Client.log.info("[dataSync] Calling attemptSendToClient()");
        Map<String, BookingDetails> bookingDetails = EntityUtils.parseRequestJson(logsEntity.getRequestJson());
        logsEntity.setErrorResponse(null);
        attemptSendToClient(bookingDetails, maxAttempts, logsEntity, start);
    }

    public void fallback(Map<String, BookingDetails> bookingDetails, Throwable t) {
        log.info("[fallback] booking id is : {}", EntityUtils.getBookingId(bookingDetails));
        log.error("[fallback] Fallback triggered due to: {}", t.getMessage());
    }

    private void attemptSendToClient(Map<String, BookingDetails> bookingDetails, int maxAttempts, LogsEntity logsEntity, long start) {
        log.info("[attemptSendToClient]  bookingId : {}", EntityUtils.getBookingId(bookingDetails));
        int attempt = 0;
        boolean success = false;
        while (attempt < maxAttempts && !success) {
            attempt++;
            try {
                if (Objects.nonNull(logsEntity.getRetryCount()))
                    logsEntity.setRetryRequestTime(LocalDateTime.now());
                success = handleSuccessfulAttempt(bookingDetails, logsEntity, start, attempt);
            } catch (Exception ex) {
                handleFailedAttempt(bookingDetails, logsEntity, ex, attempt, maxAttempts, start);
            }
        }
    }

    private boolean handleSuccessfulAttempt(Map<String, BookingDetails> bookingDetails, LogsEntity logsEntity, long start, int attempt) {
        Client.log.info("[handleSuccessfulAttempt] Attempt number: {}", attempt);
        ResponseFromTarget response = sendToClient(bookingDetails);
        Client.log.info("[handleSuccessfulAttempt] Response: {}", response);
        logsEntity.setDurationInMS(System.currentTimeMillis() - start);
        logsEntity.setStatusCode(response.getStatusCode());
        logsEntity.setSync(false);
        if (Objects.nonNull(logsEntity.getRetryCount()))
            logsEntity.setRetryResponseTime(LocalDateTime.now());
        if (Objects.equals(response.getError_code(), -1)) {
            logsEntity.setErrorResponse((String) response.getData());
            logsEntity.setSync(true);
            logsEntity.setRetryCount(
                    Objects.isNull(logsEntity.getRetryCount()) ? 1 : logsEntity.getRetryCount() + 1
            );
        } else
            logsEntity.setResponseJson((String) response.getData());
        logsEntity.setErrorCode(response.getError_code());
        logsEntity.setResponseTime(LocalDateTime.now());
        logsDao.saveSuccessResponse(logsEntity);
        return true;
    }

    private void handleFailedAttempt(Map<String, BookingDetails> bookingDetails, LogsEntity logsEntity, Exception ex, int attempt, int maxAttempts, long start) {
        Client.log.error("[handleFailedAttempt] Attempt {} failed due to: {}", attempt, ex.getMessage());
        if (Objects.nonNull(logsEntity.getRetryCount()) && logsEntity.getRetryCount() >= 1) {
            logsEntity.setRetryRequestTime(LocalDateTime.now());
        }
        reTry(attempt, maxAttempts, bookingDetails, ex);
        if (attempt == 3) {
            logsEntity.setErrorResponse(ex.getMessage());
            logsEntity.setDurationInMS(System.currentTimeMillis() - start);
            logsEntity.setSync(true);
            logsEntity.setRetryCount(
                    Objects.isNull(logsEntity.getRetryCount()) ? 1 : logsEntity.getRetryCount() + 1
            );
            if (logsEntity.getRetryCount() == 1)
                logsEntity.setResponseTime(LocalDateTime.now());
            else
                logsEntity.setRetryResponseTime(LocalDateTime.now());
            logsDao.saveErrorResponse(logsEntity);
        }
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
                                            "HTML_ERROR",
                                            "Received HTML instead of JSON: " + body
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
                                            "JSON parse error: " + e.getMessage()
                                    );
                                }
                            });
                })
                .onErrorResume(throwable -> {
                    log.error("[sendToClient] Exception while sending to target", throwable);

                    int statusCode = (throwable instanceof javax.net.ssl.SSLHandshakeException) ? 495 : 504;
                    String targetName = (throwable instanceof javax.net.ssl.SSLHandshakeException)
                            ? "SSL_HANDSHAKE_FAILED"
                            : environment.getProperty("api.target");

                    return Mono.just(new ResponseFromTarget(
                            -1,
                            "FAILURE",
                            null,
                            statusCode,
                            targetName,
                            throwable.getMessage()
                    ));
                })
                .block();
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

    private void validateBookingModificationStatus(boolean bookingModified, String bookingId, int maxAttempts, Map<String, BookingDetails> bookingDetails) {
        if (bookingModified) {
            List<LogsEntity> logByReqIdID = logsDao.getLogByReqIdID(bookingId);
            List<LogsEntity> logsEntityStream = logByReqIdID.stream()
                    .filter(logsEntity -> Objects.isNull(logsEntity.getStatusCode()) || !(logsEntity.getStatusCode() == 200 || logsEntity.getStatusCode() == 201) || logsEntity.getErrorCode() == -1)
                    .toList();
            log.info("[validateBookingModificationStatus] Booking Details: {}", logsEntityStream);
            for (LogsEntity logsEntity : logsEntityStream) {
                log.info("[validateBookingModificationStatus] Found unsynced original booking with ID: {}. Attempting sync...", logsEntity.getId());
                attemptSendToClient(bookingDetails, maxAttempts, logsEntity, System.currentTimeMillis());
            }
        }
    }
}
