package com.dsc5003.fooddelivery.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record CheckoutRequest(Long addressBookId,
                              @Size(max = 100) String remark,
                              @Min(0) Integer tablewareNumber,
                              Integer tablewareStatus) {
}
