package com.cloudstock.inventory;

import com.cloudstock.inventory.domain.InventoryItem;
import com.cloudstock.inventory.dto.ReservationItemRequest;
import com.cloudstock.inventory.dto.ReservationRequest;
import com.cloudstock.inventory.repository.InventoryItemRepository;
import com.cloudstock.inventory.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.fail-fast=false",
        "cloudstock.jwt.secret=cloudstock-super-secret-key-32b!"
})
@Testcontainers(disabledWithoutDocker = true)
class InventoryPostgresTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @MockBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void reserveUpdatesStockInPostgres() {
        inventoryItemRepository.deleteAll();
        InventoryItem item = new InventoryItem();
        item.setProductId(9L);
        item.setQuantity(5);
        inventoryItemRepository.save(item);

        inventoryService.reserve(new ReservationRequest(501L, List.of(new ReservationItemRequest(9L, 2))));

        assertEquals(3, inventoryItemRepository.findByProductId(9L).orElseThrow().getQuantity());
    }
}
