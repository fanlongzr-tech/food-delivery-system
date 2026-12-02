package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmployeeRequest(
        @NotBlank @Size(max = 32) String name,
        @NotBlank @Size(max = 32) String username,
        @Size(max = 64) String password,
        @NotBlank @Size(max = 16) String phone,
        Integer sex,
        @NotBlank @Size(max = 18) String idNumber,
        Integer status) {
}
