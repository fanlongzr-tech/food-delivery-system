package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record OrderItemVO(Long id, String name, String image, Long dishId, Long setmealId,
                          String dishFlavor, Integer number, BigDecimal amount, BigDecimal subtotal) {
}
