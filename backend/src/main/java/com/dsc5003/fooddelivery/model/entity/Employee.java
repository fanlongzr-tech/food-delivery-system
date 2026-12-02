package com.dsc5003.fooddelivery.model.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Employee {
    private Long id;
    private String name;
    private String username;
    private String password;
    private String phone;
    private Integer sex;
    private String idNumber;
    private Integer status;
    private LocalDateTime createTime;
}
