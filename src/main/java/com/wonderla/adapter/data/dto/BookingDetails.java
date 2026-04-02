package com.wonderla.adapter.data.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class BookingDetails {
    private PostObj postObj;
    private Map<String, SelectedCategory> selectedCatgObj;
    private Map<String, Meal> mealObj;
    private PaymentDetails payment_details;
}

