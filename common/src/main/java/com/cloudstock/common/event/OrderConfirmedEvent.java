package com.cloudstock.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderConfirmedEvent(
        UUID eventId,
        Long orderId,
        Long customerId,
        BigDecimal total,
        List<OrderItemEvent> items,
        Instant occurredAt
) {
}
