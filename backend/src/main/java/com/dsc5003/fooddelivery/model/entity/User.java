package com.dsc5003.fooddelivery.model.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String openid;
    private String name;
    private String phone;
    private Integer sex;
    private String idNumber;
    private String avatar;
    private LocalDateTime createTime;
}
