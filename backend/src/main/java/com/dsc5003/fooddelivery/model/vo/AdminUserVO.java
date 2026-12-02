package com.dsc5003.fooddelivery.model.vo;

import java.time.LocalDateTime;

public record AdminUserVO(Long id, String name, String phone, LocalDateTime createTime) {
}
