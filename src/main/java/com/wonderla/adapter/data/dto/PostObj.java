package com.wonderla.adapter.data.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class PostObj {
    private String bookingId;
    private int totalPersonCount;
    private String visitDate;
    private String branchId;
    private String name;
    private String mobileNo;
    private String emailId;
    private String giftName;
    private String giftEmail;
    private String giftMobile;
    private String pinCode;
    private double collectedAmount;
    private double totalMealAmount;
    private double totalTransAmount;
    private double totalTax;
    private String dayCode;
    private double discAmount;
    private double vouDiscAmount;
    private String appliedCouponIntCode;
    private String appliedCouponCode;
    private String selectedPkgIntCode;
    private String gstnNo;
    private double uiCessAmount;
    private String sessionId;
    private String finYear;
    private double uiGrandTotal;
    private String modbookingId;
    private double oldBookingGrandTotal;
    private String gateway;
    private String taxType;
    private String isMultiCatgCoupon;
    private String enteredCreditNoteNumber;
    @JsonProperty("UTM_SOURCE")
    private String UTM_SOURCE;
    private String kiosk;
    private double partial_refund_amt;
    private double parRefMiscAmt;
    private String modification_status;
    private String is_refunded;
    private double refund_amount;
    private double misc_ch;
}
