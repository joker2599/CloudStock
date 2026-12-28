package com.cloudstock.common.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductUpdatedEvent(
        UUID eventId,
        Long productId,
        String sku,
        String name,
        BigDecimal price,
        Instant occurredAt
) {
}
