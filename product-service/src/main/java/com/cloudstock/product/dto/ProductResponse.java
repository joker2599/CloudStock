package com.cloudstock.product.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String sku,
        String nombre,
        String descripcion,
        BigDecimal precio,
        Integer stock,
        boolean activo,
        Instant creadoEn,
        Instant actualizadoEn
) {
}
