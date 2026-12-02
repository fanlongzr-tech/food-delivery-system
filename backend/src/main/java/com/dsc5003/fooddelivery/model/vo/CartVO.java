package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;
import java.util.List;

public record CartVO(List<CartItemVO> items, BigDecimal totalAmount, int totalNumber) {
}
