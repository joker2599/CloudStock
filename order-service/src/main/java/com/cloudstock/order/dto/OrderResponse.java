package com.cloudstock.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long clienteId,
        String clienteNombre,
        String estado,
        BigDecimal total,
        Instant creadoEn,
        List<OrderItemResponse> items
) {
}
