package com.cloudstock.order.client;

import com.cloudstock.order.dto.ProductView;
import com.cloudstock.order.exception.RemoteServiceException;
import com.cloudstock.order.exception.ResourceNotFoundException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(
            RestClient.Builder builder,
            @Value("${cloudstock.product.base-url}") String baseUrl
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @CircuitBreaker(name = "product", fallbackMethod = "getProductFallback")
    @Retry(name = "product")
    public ProductView getProduct(Long productId) {
        return restClient.get()
                .uri("/api/productos/{id}", productId)
                .headers(this::copyAuthorization)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                    if (response.getStatusCode().value() == 404) {
                        throw new ResourceNotFoundException("Producto no encontrado: " + productId);
                    }
                    throw new RemoteServiceException("Error al consultar el producto " + productId);
                })
                .body(ProductView.class);
    }

    private ProductView getProductFallback(Long productId, Throwable throwable) {
        if (throwable instanceof ResourceNotFoundException notFound) {
            throw notFound;
        }
        throw new RemoteServiceException("El servicio de productos no está disponible");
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
