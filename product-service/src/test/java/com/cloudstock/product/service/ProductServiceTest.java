package com.cloudstock.product.service;

import com.cloudstock.product.client.InventoryClient;
import com.cloudstock.product.domain.Product;
import com.cloudstock.product.dto.ProductRequest;
import com.cloudstock.product.dto.ProductResponse;
import com.cloudstock.product.exception.BusinessException;
import com.cloudstock.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private InventoryClient inventoryClient;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private ProductService productService;

    @Test
    void createPersistsProductAndInitializesInventory() {
        ProductRequest request = new ProductRequest("SKU-100", "Hub USB", "Hub 4 puertos", new BigDecimal("45900"), 12);
        when(productRepository.existsBySku("SKU-100")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            setId(product, 10L);
            return product;
        });

        ProductResponse response = productService.create(request);

        assertEquals(10L, response.id());
        assertEquals("Hub USB", response.nombre());
        assertEquals(12, response.stock());
        verify(inventoryClient).initialize(10L, 12);
    }

    @Test
    void createRejectsNegativePrice() {
        ProductRequest request = new ProductRequest("SKU-100", "Hub USB", "Hub", new BigDecimal("-1"), 1);
        assertThrows(BusinessException.class, () -> productService.create(request));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getByIdReturnsProduct() {
        Product product = new Product();
        setId(product, 1L);
        product.setSku("SKU-001");
        product.setName("Teclado");
        product.setPrice(new BigDecimal("100"));
        product.setActive(true);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(inventoryClient.getStock(1L)).thenReturn(8);

        ProductResponse response = productService.getById(1L);

        assertEquals("Teclado", response.nombre());
        assertEquals(8, response.stock());
    }

    private void setId(Product product, Long id) {
        try {
            var field = Product.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(product, id);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
