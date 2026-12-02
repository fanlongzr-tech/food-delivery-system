package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotNull Integer type,
        @NotBlank @Size(max = 32) String name,
        Integer sort,
        Integer status) {
}
