package com.dsc5003.fooddelivery.model.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Dish {
    private Long id;
    private String name;
    private Long categoryId;
    private BigDecimal price;
    private String image;
    private String description;
    private Integer status;
    private Integer stock;
    private Integer sort;
}
