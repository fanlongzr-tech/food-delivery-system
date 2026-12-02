package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SetmealDishRequest(@NotNull Long dishId, @NotNull @Min(1) Integer copies) {
}
