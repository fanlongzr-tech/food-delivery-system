package com.dsc5003.fooddelivery.model.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DishSalesRow {
    private Long dishId;
    private Long unitsSold;
    private BigDecimal grossRevenue;
}
