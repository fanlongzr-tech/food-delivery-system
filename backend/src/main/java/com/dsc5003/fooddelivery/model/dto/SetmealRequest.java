package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record SetmealRequest(
        @NotNull Long categoryId,
        @NotBlank @Size(max = 64) String name,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        Integer status,
        @Min(0) Integer stock,
        @Size(max = 255) String description,
        @Size(max = 255) String image,
        List<@Valid SetmealDishRequest> dishes) {
}
