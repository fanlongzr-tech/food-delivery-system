package com.dsc5003.fooddelivery.model.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class UserStatsRow {
    private Long completedOrders;
    private BigDecimal totalSpent;
}
