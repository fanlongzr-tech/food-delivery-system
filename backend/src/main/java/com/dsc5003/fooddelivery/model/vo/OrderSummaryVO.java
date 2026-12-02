package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderSummaryVO(Long id, String number, Integer status, Integer payStatus, BigDecimal amount,
                             LocalDateTime orderTime, String consignee, String customerNickname) {
}
