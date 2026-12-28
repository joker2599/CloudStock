package com.cloudstock.inventory.messaging;

import com.cloudstock.common.event.KafkaTopics;
import com.cloudstock.common.event.ProductCreatedEvent;
import com.cloudstock.common.event.ProductDeletedEvent;
import com.cloudstock.inventory.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ProductEventListener {

    private static final Logger log = LoggerFactory.getLogger(ProductEventListener.class);

    private final InventoryService inventoryService;

    public ProductEventListener(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @KafkaListener(topics = KafkaTopics.PRODUCT_CREATED, groupId = "inventory-service")
    public void onProductCreated(ProductCreatedEvent event) {
        log.info("Producto creado recibido: {}", event.productId());
        inventoryService.onProductCreated(event);
    }

    @KafkaListener(topics = KafkaTopics.PRODUCT_DELETED, groupId = "inventory-service")
    public void onProductDeleted(ProductDeletedEvent event) {
        log.info("Producto eliminado recibido: {}", event.productId());
        inventoryService.onProductDeleted(event);
    }
}
