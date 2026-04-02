package com.wonderla.adapter.data.dto.request;

import lombok.Data;

@Data
public class LogByFilterRequest {
    private Boolean isStatusIsNull;
    private Boolean isResponseJsonIsNull;
    private Boolean isErrorResponse;
    private Integer errorCode;
    private String sort = "ASC";
    private String startDate;
    private String endDate;
    private String reqId;
}
