package com.cloudstock.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record InventoryInitRequest(
        @NotNull Long productId,
        @NotNull @Min(0) Integer quantity
) {
}
