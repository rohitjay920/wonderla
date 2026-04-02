package com.wonderla.adapter.data.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class SelectedCategory {
    private String productID;
    private String batchVariantID;
    private int qty;
    private String branchId;
    @JsonProperty("ChildBatchVariant")
    private String ChildBatchVariant;
    private double item_net_amount;
    private double base_rate;
    private String ref_catg_cd;
    private int inventory_qty;
    private int ft_flag;
}

