package com.dsc5003.fooddelivery.model.vo;

public record UserLoginVO(String token, String role, UserVO user) {
}
