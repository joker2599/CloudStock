package com.cloudstock.order.client;

import com.cloudstock.order.dto.OrderItemRequest;
import com.cloudstock.order.exception.ConflictException;
import com.cloudstock.order.exception.RemoteServiceException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Map;

@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(
            RestClient.Builder builder,
            @Value("${cloudstock.inventory.base-url}") String baseUrl
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @CircuitBreaker(name = "inventory", fallbackMethod = "reserveFallback")
    @Retry(name = "inventory")
    public void reserve(Long orderId, List<OrderItemRequest> items) {
        List<Map<String, Object>> payloadItems = items.stream()
                .map(item -> Map.<String, Object>of(
                        "productId", item.productoId(),
                        "quantity", item.cantidad()
                ))
                .toList();

        restClient.post()
                .uri("/api/inventario/reservas")
                .headers(this::copyAuthorization)
                .body(Map.of("orderId", orderId, "items", payloadItems))
                .retrieve()
                .onStatus(status -> status.value() == 409, (request, response) -> {
                    throw new ConflictException("Inventario insuficiente para confirmar el pedido");
                })
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    throw new ConflictException("No fue posible reservar el inventario del pedido");
                })
                .toBodilessEntity();
    }

    @CircuitBreaker(name = "inventory")
    public void release(Long orderId) {
        try {
            restClient.post()
                    .uri("/api/inventario/reservas/{orderId}/liberar", orderId)
                    .headers(this::copyAuthorization)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
            // Compensation is best-effort; inventory remains protected by reservation idempotency.
        }
    }

    private void reserveFallback(Long orderId, List<OrderItemRequest> items, Throwable throwable) {
        if (throwable instanceof ConflictException conflict) {
            throw conflict;
        }
        throw new RemoteServiceException("El servicio de inventario no está disponible");
    }

    private void copyAuthorization(HttpHeaders headers) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }
        String authorization = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null) {
            headers.set(HttpHeaders.AUTHORIZATION, authorization);
        }
    }
}
