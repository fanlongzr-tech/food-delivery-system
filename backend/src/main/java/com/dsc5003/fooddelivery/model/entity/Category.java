package com.dsc5003.fooddelivery.model.entity;

import lombok.Data;

@Data
public class Category {
    private Long id;
    private Integer type;
    private String name;
    private Integer sort;
    private Integer status;
}
