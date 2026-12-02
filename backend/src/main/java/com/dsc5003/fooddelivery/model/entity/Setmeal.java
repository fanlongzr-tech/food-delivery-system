package com.dsc5003.fooddelivery.model.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Setmeal {
    private Long id;
    private Long categoryId;
    private String name;
    private BigDecimal price;
    private Integer status;
    private Integer stock;
    private String description;
    private String image;
}
