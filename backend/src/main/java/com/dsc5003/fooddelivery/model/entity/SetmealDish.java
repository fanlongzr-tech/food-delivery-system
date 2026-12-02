package com.dsc5003.fooddelivery.model.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SetmealDish {
    private Long id;
    private Long setmealId;
    private Long dishId;
    private String name;
    private BigDecimal price;
    private Integer copies;
    /** Joined from dish for display only; not a column of setmeal_dish. */
    private String image;
}
