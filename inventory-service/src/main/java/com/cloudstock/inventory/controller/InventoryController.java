package com.cloudstock.inventory.controller;

import com.cloudstock.inventory.dto.InventoryAdjustRequest;
import com.cloudstock.inventory.dto.InventoryInitRequest;
import com.cloudstock.inventory.dto.InventoryResponse;
import com.cloudstock.inventory.dto.ReservationRequest;
import com.cloudstock.inventory.dto.ReservationResponse;
import com.cloudstock.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventario")
@Tag(name = "Inventario")
@SecurityRequirement(name = "bearer-jwt")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/{productoId}")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @Operation(summary = "Consultar existencias de un producto")
    public InventoryResponse get(@PathVariable Long productoId) {
        return inventoryService.getByProductId(productoId);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Inicializar inventario de un producto")
    public ResponseEntity<InventoryResponse> initialize(@Valid @RequestBody InventoryInitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.initialize(request));
    }

    @PutMapping("/{productoId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ajustar existencias")
    public InventoryResponse adjust(@PathVariable Long productoId, @Valid @RequestBody InventoryAdjustRequest request) {
        return inventoryService.adjust(productoId, request);
    }

    @PostMapping("/reservas")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @Operation(summary = "Reservar y descontar inventario de un pedido")
    public ReservationResponse reserve(@Valid @RequestBody ReservationRequest request) {
        return inventoryService.reserve(request);
    }

    @PostMapping("/reservas/{pedidoId}/liberar")
    @PreAuthorize("hasAnyRole('ADMIN','USER')")
    @Operation(summary = "Liberar una reserva y restaurar existencias")
    public ReservationResponse release(@PathVariable Long pedidoId) {
        return inventoryService.release(pedidoId);
    }
}
