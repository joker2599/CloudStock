package com.cloudstock.product.client;

import com.cloudstock.product.dto.InventoryView;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

@Component
public class InventoryClient {

    private static final Logger log = LoggerFactory.getLogger(InventoryClient.class);

    private final RestClient restClient;

    public InventoryClient(
            RestClient.Builder builder,
            @Value("${cloudstock.inventory.base-url}") String baseUrl
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @CircuitBreaker(name = "inventory", fallbackMethod = "getStockFallback")
    @Retry(name = "inventory")
    public Integer getStock(Long productId) {
        InventoryView view = restClient.get()
                .uri("/api/inventario/{id}", productId)
                .headers(this::copyAuthorization)
                .retrieve()
                .body(InventoryView.class);
        return view == null ? null : view.quantity();
    }

    @CircuitBreaker(name = "inventory", fallbackMethod = "initializeFallback")
    @Retry(name = "inventory")
    public void initialize(Long productId, Integer quantity) {
        restClient.post()
                .uri("/api/inventario")
                .headers(this::copyAuthorization)
                .body(Map.of("productId", productId, "quantity", quantity == null ? 0 : quantity))
                .retrieve()
                .toBodilessEntity();
    }

    private Integer getStockFallback(Long productId, Throwable throwable) {
        log.warn("No fue posible consultar inventario del producto {}: {}", productId, throwable.getMessage());
        return null;
    }

    private void initializeFallback(Long productId, Integer quantity, Throwable throwable) {
        log.warn("No fue posible inicializar inventario del producto {}. Se delega al evento Kafka. Causa: {}",
                productId, throwable.getMessage());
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
