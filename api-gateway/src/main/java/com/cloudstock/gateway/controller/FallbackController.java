package com.cloudstock.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

@RestController
public class FallbackController {

    @RequestMapping("/fallback/auth")
    public Mono<ResponseEntity<Map<String, Object>>> authFallback() {
        return fallback("auth-service");
    }

    @RequestMapping("/fallback/products")
    public Mono<ResponseEntity<Map<String, Object>>> productFallback() {
        return fallback("product-service");
    }

    @RequestMapping("/fallback/inventory")
    public Mono<ResponseEntity<Map<String, Object>>> inventoryFallback() {
        return fallback("inventory-service");
    }

    @RequestMapping("/fallback/orders")
    public Mono<ResponseEntity<Map<String, Object>>> orderFallback() {
        return fallback("order-service");
    }

    private Mono<ResponseEntity<Map<String, Object>>> fallback(String service) {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", 503,
                "error", "Service Unavailable",
                "message", "El servicio " + service + " no está disponible temporalmente"
        )));
    }
}
