package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record CheckoutResultVO(Long orderId, String orderNumber, BigDecimal amount, Integer status) {
}
