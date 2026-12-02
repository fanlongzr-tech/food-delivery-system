package com.dsc5003.fooddelivery.model.vo;

import java.math.BigDecimal;
import java.util.List;

public record SetmealDetailVO(Long id, String name, BigDecimal price, Integer stock, String image,
                              String description, List<SetmealItemVO> dishes) {
}
