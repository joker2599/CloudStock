package com.cloudstock.order.dto;

public record CustomerResponse(
        Long id,
        String nombre,
        String email,
        String telefono,
        String direccion
) {
}
