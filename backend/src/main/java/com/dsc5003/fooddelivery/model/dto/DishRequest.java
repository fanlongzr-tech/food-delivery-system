package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record DishRequest(
        @NotBlank @Size(max = 64) String name,
        @NotNull Long categoryId,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @Size(max = 255) String image,
        @Size(max = 255) String description,
        Integer status,
        @Min(0) Integer stock,
        Integer sort) {
}
