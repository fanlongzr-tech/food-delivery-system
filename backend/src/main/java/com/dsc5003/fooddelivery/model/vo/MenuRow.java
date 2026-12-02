package com.dsc5003.fooddelivery.model.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * Row returned by v_active_menu (section 5.5 GET /menu).
 */
@Data
public class MenuRow {
    private Long dishId;
    private String dishName;
    private BigDecimal price;
    private Integer stock;
    private String image;
    private String description;
    private Integer dishSort;
    private Long categoryId;
    private String categoryName;
    private Integer categorySort;
}
