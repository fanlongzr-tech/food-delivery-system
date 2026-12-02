package com.dsc5003.fooddelivery.model.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DailySalesRow {
    private Long categoryId;
    private Long dishId;
    private String dishName;
    private Long totalOrders;
    private Long totalQuantity;
    private BigDecimal totalRevenue;
}
