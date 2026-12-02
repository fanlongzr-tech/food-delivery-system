package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record SetmealVO(Long id, String name, BigDecimal price, Integer stock, String image, String description) {
}
