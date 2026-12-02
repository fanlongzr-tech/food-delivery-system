package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @NotBlank @Size(max = 50) String consignee,
        Integer sex,
        @NotBlank @Size(max = 16) String phone,
        String provinceCode,
        String provinceName,
        String cityCode,
        String cityName,
        String districtCode,
        String districtName,
        @NotBlank @Size(max = 200) String detail,
        @Size(max = 32) String label,
        Integer isDefault) {
}
