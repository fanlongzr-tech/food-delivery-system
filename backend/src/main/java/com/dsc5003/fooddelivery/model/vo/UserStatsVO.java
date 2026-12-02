package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record UserStatsVO(long completedOrders, BigDecimal totalSpent) {
}
