package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;

public record SetmealItemVO(Long dishId, String name, BigDecimal price, Integer copies, String image) {
}
