package com.wonderla.adapter.data.dto;

import lombok.Data;

@Data
public class Meal {
    private String bundleId;
    private String bundleProductID;
    private String productId;
    private int meal_qty;
    private double tot_meal_amt;
}

