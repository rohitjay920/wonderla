package com.wonderla.adapter.data.dto;

import lombok.Data;

@Data
public class PaymentDetails {
    private String gateway;
    private String status;
    private String gateway_response;
    private String payment_mode;
}
