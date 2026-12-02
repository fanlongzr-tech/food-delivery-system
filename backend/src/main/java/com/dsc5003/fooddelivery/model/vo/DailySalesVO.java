package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record DailySalesVO(Long categoryId, Long dishId, String dishName, Long totalOrders,
                           Long totalQuantity, BigDecimal totalRevenue) {
}
