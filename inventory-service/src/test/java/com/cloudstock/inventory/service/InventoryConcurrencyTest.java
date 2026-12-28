package com.cloudstock.inventory.service;

import com.cloudstock.inventory.domain.InventoryItem;
import com.cloudstock.inventory.dto.ReservationItemRequest;
import com.cloudstock.inventory.dto.ReservationRequest;
import com.cloudstock.inventory.repository.InventoryItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class InventoryConcurrencyTest {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryItemRepository inventoryItemRepository;

    @MockBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @BeforeEach
    void setUp() {
        inventoryItemRepository.deleteAll();
        InventoryItem item = new InventoryItem();
        item.setProductId(1L);
        item.setQuantity(10);
        inventoryItemRepository.save(item);
    }

    @Test
    void concurrentReservationsDoNotOversell() throws InterruptedException {
        int threads = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            long orderId = 1000L + i;
            executor.submit(() -> {
                try {
                    start.await();
                    inventoryService.reserve(new ReservationRequest(orderId, List.of(new ReservationItemRequest(1L, 1))));
                    success.incrementAndGet();
                } catch (Exception ex) {
                    rejected.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();
        done.await();
        executor.shutdown();

        int remaining = inventoryItemRepository.findByProductId(1L).orElseThrow().getQuantity();
        assertEquals(10, success.get());
        assertEquals(10, rejected.get());
        assertEquals(0, remaining);
        assertTrue(success.get() + remaining == 10);
    }
}
