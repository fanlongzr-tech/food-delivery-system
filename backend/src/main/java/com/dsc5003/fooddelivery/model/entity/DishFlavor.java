package com.dsc5003.fooddelivery.model.entity;

import lombok.Data;

@Data
public class DishFlavor {
    private Long id;
    private Long dishId;
    private String name;
    private String value;
}
