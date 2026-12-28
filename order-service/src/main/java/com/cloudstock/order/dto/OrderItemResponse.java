package com.cloudstock.order.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long productoId,
        String nombreProducto,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal subtotal
) {
}
