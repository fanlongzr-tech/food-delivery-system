package com.dsc5003.fooddelivery.model.vo;

import java.time.LocalDateTime;

public record EmployeeVO(Long id, String name, String username, String phone, Integer sex,
                         String idNumber, Integer status, LocalDateTime createTime) {
}
