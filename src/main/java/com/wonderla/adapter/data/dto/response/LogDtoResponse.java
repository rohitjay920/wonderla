package com.wonderla.adapter.data.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LogDtoResponse {

    private String reqId;
    private Integer statusCode;
    private Integer errorCode;
    private String requestJson;
    private String requestTime;
    private String source;
    private String target;
    private String responseJson;
    private String errorResponse;
    private long durationInMS;
    private boolean isSync;
    private String responseTime;
    private Integer retryCount;
    private String retryResponseTime;
    private String retryRequestTime;
    private String modifiedRequestJson;
}
