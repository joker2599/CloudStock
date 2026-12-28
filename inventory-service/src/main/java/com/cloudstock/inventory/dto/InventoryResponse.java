package com.cloudstock.inventory.dto;

public record InventoryResponse(
        Long productId,
        Integer quantity
) {
}
