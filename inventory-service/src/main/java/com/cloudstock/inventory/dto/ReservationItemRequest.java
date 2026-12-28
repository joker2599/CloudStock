package com.cloudstock.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReservationItemRequest(
        @NotNull Long productId,
        @NotNull @Min(1) Integer quantity
) {
}
