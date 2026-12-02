package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record AdminSetmealVO(Long id, Long categoryId, String name, BigDecimal price, Integer status,
                             Integer stock, String description, String image) {
}
