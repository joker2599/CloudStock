package com.cloudstock.product.controller;

import com.cloudstock.common.security.JwtSupport;
import com.cloudstock.product.dto.ProductResponse;
import com.cloudstock.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductControllerSecurityTest {

    private static final String SECRET = "cloudstock-super-secret-key-32b!";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void listRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/productos"))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanListProducts() throws Exception {
        when(productService.list(any())).thenReturn(new PageImpl<>(List.of(
                new ProductResponse(1L, "SKU-001", "Teclado", "desc", new BigDecimal("10"), 5, true, Instant.now(), Instant.now())
        )));

        mockMvc.perform(get("/api/productos")
                        .header("Authorization", "Bearer " + token("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void userCannotCreateProduct() throws Exception {
        mockMvc.perform(post("/api/productos")
                        .header("Authorization", "Bearer " + token("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku":"SKU-9","nombre":"Cable","precio":1000,"stockInicial":3}
                                """))
                .andExpect(status().isForbidden());
    }

    private String token(String role) {
        return JwtSupport.generateToken(SECRET, role.toLowerCase(), 1L, List.of(role), 60_000);
    }
}
