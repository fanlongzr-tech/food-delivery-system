package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record DashboardVO(long todayOrders, BigDecimal todayRevenue, long pendingOrders) {
}
