package com.cloudstock.inventory.dto;

public record ReservationResponse(
        Long orderId,
        String status
) {
}
