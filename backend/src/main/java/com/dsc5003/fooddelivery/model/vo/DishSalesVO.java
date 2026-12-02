package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record DishSalesVO(Long dishId, Long unitsSold, BigDecimal grossRevenue) {
}
