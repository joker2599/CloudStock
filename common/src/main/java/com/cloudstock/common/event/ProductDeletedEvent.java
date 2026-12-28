package com.cloudstock.common.event;

import java.time.Instant;
import java.util.UUID;

public record ProductDeletedEvent(
        UUID eventId,
        Long productId,
        Instant occurredAt
) {
}
