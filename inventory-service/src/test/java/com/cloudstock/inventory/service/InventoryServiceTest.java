package com.cloudstock.inventory.service;

import com.cloudstock.inventory.domain.InventoryItem;
import com.cloudstock.inventory.dto.ReservationItemRequest;
import com.cloudstock.inventory.dto.ReservationRequest;
import com.cloudstock.inventory.dto.ReservationResponse;
import com.cloudstock.inventory.exception.InsufficientStockException;
import com.cloudstock.inventory.repository.InventoryItemRepository;
import com.cloudstock.inventory.repository.InventoryReservationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private InventoryItemRepository inventoryItemRepository;
    @Mock
    private InventoryReservationRepository reservationRepository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private InventoryService inventoryService;

    @Test
    void reserveDecrementsStockWhenAvailable() {
        InventoryItem item = new InventoryItem();
        item.setProductId(1L);
        item.setQuantity(10);
        when(reservationRepository.findByOrderId(50L)).thenReturn(Optional.empty());
        when(inventoryItemRepository.findByProductId(1L)).thenReturn(Optional.of(item));
        when(inventoryItemRepository.decrementIfAvailable(1L, 3)).thenReturn(1);
        when(reservationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ReservationResponse response = inventoryService.reserve(
                new ReservationRequest(50L, List.of(new ReservationItemRequest(1L, 3)))
        );

        assertEquals("RESERVED", response.status());
        verify(inventoryItemRepository).decrementIfAvailable(1L, 3);
    }

    @Test
    void reserveRejectsWhenStockIsInsufficient() {
        InventoryItem item = new InventoryItem();
        item.setProductId(1L);
        item.setQuantity(1);
        when(reservationRepository.findByOrderId(50L)).thenReturn(Optional.empty());
        when(inventoryItemRepository.findByProductId(1L)).thenReturn(Optional.of(item));
        when(inventoryItemRepository.decrementIfAvailable(1L, 3)).thenReturn(0);

        assertThrows(InsufficientStockException.class, () -> inventoryService.reserve(
                new ReservationRequest(50L, List.of(new ReservationItemRequest(1L, 3)))
        ));
        verify(reservationRepository, never()).save(any());
    }
}
