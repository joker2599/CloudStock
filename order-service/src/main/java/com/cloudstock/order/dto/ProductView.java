package com.cloudstock.order.dto;

import java.math.BigDecimal;

public record ProductView(
        Long id,
        String sku,
        String nombre,
        BigDecimal precio,
        Integer stock,
        boolean activo
) {
}
