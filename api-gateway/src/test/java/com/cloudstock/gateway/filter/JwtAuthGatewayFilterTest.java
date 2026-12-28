package com.cloudstock.gateway.filter;

import com.cloudstock.common.security.JwtSupport;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtAuthGatewayFilterTest {

    private static final String SECRET = "cloudstock-super-secret-key-32b!";
    private final JwtAuthGatewayFilter filter = new JwtAuthGatewayFilter(SECRET);

    @Test
    void allowsLoginWithoutToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/login").build()
        );
        AtomicBoolean continued = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            continued.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        assertTrue(continued.get());
    }

    @Test
    void rejectsProtectedEndpointWithoutToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/productos").build()
        );

        filter.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void forwardsAuthenticatedRequest() {
        String token = JwtSupport.generateToken(SECRET, "admin", 1L, List.of("ADMIN"), 60_000);
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/productos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .build()
        );
        AtomicBoolean continued = new AtomicBoolean(false);

        filter.filter(exchange, ex -> {
            continued.set(true);
            assertEquals("admin", ex.getRequest().getHeaders().getFirst("X-User-Name"));
            return Mono.empty();
        }).block();

        assertTrue(continued.get());
    }
}
