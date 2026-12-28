package com.cloudstock.product.dto;

public record InventoryView(
        Long productId,
        Integer quantity
) {
}
