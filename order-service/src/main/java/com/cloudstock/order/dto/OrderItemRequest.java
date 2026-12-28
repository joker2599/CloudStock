package com.cloudstock.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderItemRequest(
        @NotNull Long productoId,
        @NotNull @Min(1) Integer cantidad
) {
}
