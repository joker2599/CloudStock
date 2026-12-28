package com.cloudstock.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record ReservationRequest(
        @NotNull Long orderId,
        @NotEmpty List<@Valid ReservationItemRequest> items
) {
}
