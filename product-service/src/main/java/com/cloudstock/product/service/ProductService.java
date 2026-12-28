package com.cloudstock.product.service;

import com.cloudstock.common.event.KafkaTopics;
import com.cloudstock.common.event.ProductCreatedEvent;
import com.cloudstock.common.event.ProductDeletedEvent;
import com.cloudstock.common.event.ProductUpdatedEvent;
import com.cloudstock.product.client.InventoryClient;
import com.cloudstock.product.domain.Product;
import com.cloudstock.product.dto.ProductRequest;
import com.cloudstock.product.dto.ProductResponse;
import com.cloudstock.product.exception.BusinessException;
import com.cloudstock.product.exception.ResourceNotFoundException;
import com.cloudstock.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final InventoryClient inventoryClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public ProductService(
            ProductRepository productRepository,
            InventoryClient inventoryClient,
            KafkaTemplate<String, Object> kafkaTemplate
    ) {
        this.productRepository = productRepository;
        this.inventoryClient = inventoryClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        validatePrice(request.precio());
        if (productRepository.existsBySku(request.sku())) {
            throw new BusinessException("Ya existe un producto con el SKU " + request.sku());
        }

        Product product = new Product();
        apply(product, request);
        Product saved = productRepository.save(product);

        int initialStock = request.stockInicial() == null ? 0 : request.stockInicial();
        inventoryClient.initialize(saved.getId(), initialStock);
        publish(KafkaTopics.PRODUCT_CREATED, String.valueOf(saved.getId()), new ProductCreatedEvent(
                UUID.randomUUID(),
                saved.getId(),
                saved.getSku(),
                saved.getName(),
                saved.getPrice(),
                initialStock,
                Instant.now()
        ));
        return toResponse(saved, initialStock);
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {
        Product product = find(id);
        return toResponse(product, inventoryClient.getStock(id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> list(Pageable pageable) {
        return productRepository.findAll(pageable)
                .map(product -> toResponse(product, inventoryClient.getStock(product.getId())));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        validatePrice(request.precio());
        Product product = find(id);
        if (productRepository.existsBySkuAndIdNot(request.sku(), id)) {
            throw new BusinessException("Ya existe un producto con el SKU " + request.sku());
        }
        apply(product, request);
        Product saved = productRepository.save(product);
        publish(KafkaTopics.PRODUCT_UPDATED, String.valueOf(saved.getId()), new ProductUpdatedEvent(
                UUID.randomUUID(),
                saved.getId(),
                saved.getSku(),
                saved.getName(),
                saved.getPrice(),
                Instant.now()
        ));
        return toResponse(saved, inventoryClient.getStock(id));
    }

    @Transactional
    public void delete(Long id) {
        Product product = find(id);
        productRepository.delete(product);
        publish(KafkaTopics.PRODUCT_DELETED, String.valueOf(id), new ProductDeletedEvent(
                UUID.randomUUID(),
                id,
                Instant.now()
        ));
    }

    private Product find(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + id));
    }

    private void apply(Product product, ProductRequest request) {
        product.setSku(request.sku());
        product.setName(request.nombre());
        product.setDescription(request.descripcion());
        product.setPrice(request.precio());
        product.setActive(true);
    }

    private void validatePrice(BigDecimal price) {
        if (price.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("El precio no puede ser negativo");
        }
    }

    private ProductResponse toResponse(Product product, Integer stock) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                stock,
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    private void publish(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, event);
        } catch (Exception ex) {
            log.warn("No fue posible publicar el evento en {}: {}", topic, ex.getMessage());
        }
    }
}
