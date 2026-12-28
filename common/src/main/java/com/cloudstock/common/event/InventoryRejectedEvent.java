package com.cloudstock.common.event;

import java.time.Instant;
import java.util.UUID;

public record InventoryRejectedEvent(
        UUID eventId,
        Long orderId,
        String reason,
        Instant occurredAt
) {
}
