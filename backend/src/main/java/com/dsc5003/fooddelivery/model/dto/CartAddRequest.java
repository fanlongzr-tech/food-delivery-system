package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CartAddRequest(Long dishId, Long setmealId, String dishFlavor,
                             @NotNull @Min(1) Integer number) {
}
