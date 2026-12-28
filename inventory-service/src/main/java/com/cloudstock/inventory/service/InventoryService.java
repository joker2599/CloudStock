package com.cloudstock.inventory.service;

import com.cloudstock.common.event.InventoryRejectedEvent;
import com.cloudstock.common.event.InventoryReservedEvent;
import com.cloudstock.common.event.KafkaTopics;
import com.cloudstock.common.event.ProductCreatedEvent;
import com.cloudstock.common.event.ProductDeletedEvent;
import com.cloudstock.inventory.domain.InventoryItem;
import com.cloudstock.inventory.domain.InventoryReservation;
import com.cloudstock.inventory.domain.InventoryReservationItem;
import com.cloudstock.inventory.domain.ReservationStatus;
import com.cloudstock.inventory.dto.InventoryAdjustRequest;
import com.cloudstock.inventory.dto.InventoryInitRequest;
import com.cloudstock.inventory.dto.InventoryResponse;
import com.cloudstock.inventory.dto.ReservationItemRequest;
import com.cloudstock.inventory.dto.ReservationRequest;
import com.cloudstock.inventory.dto.ReservationResponse;
import com.cloudstock.inventory.exception.InsufficientStockException;
import com.cloudstock.inventory.exception.ResourceNotFoundException;
import com.cloudstock.inventory.repository.InventoryItemRepository;
import com.cloudstock.inventory.repository.InventoryReservationRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryService {

    private final InventoryItemRepository inventoryItemRepository;
    private final InventoryReservationRepository reservationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public InventoryService(
            InventoryItemRepository inventoryItemRepository,
            InventoryReservationRepository reservationRepository,
            KafkaTemplate<String, Object> kafkaTemplate
    ) {
        this.inventoryItemRepository = inventoryItemRepository;
        this.reservationRepository = reservationRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional(readOnly = true)
    public InventoryResponse getByProductId(Long productId) {
        InventoryItem item = inventoryItemRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventario no encontrado para el producto " + productId));
        return toResponse(item);
    }

    @Transactional
    public InventoryResponse initialize(InventoryInitRequest request) {
        return inventoryItemRepository.findByProductId(request.productId())
                .map(this::toResponse)
                .orElseGet(() -> {
                    InventoryItem item = new InventoryItem();
                    item.setProductId(request.productId());
                    item.setQuantity(request.quantity());
                    return toResponse(inventoryItemRepository.save(item));
                });
    }

    @Transactional
    public InventoryResponse adjust(Long productId, InventoryAdjustRequest request) {
        InventoryItem item = inventoryItemRepository.findByProductIdForUpdate(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventario no encontrado para el producto " + productId));
        item.setQuantity(request.quantity());
        return toResponse(item);
    }

    @Transactional
    public ReservationResponse reserve(ReservationRequest request) {
        return reservationRepository.findByOrderId(request.orderId())
                .map(existing -> new ReservationResponse(existing.getOrderId(), existing.getStatus().name()))
                .orElseGet(() -> doReserve(request));
    }

    @Transactional
    public ReservationResponse release(Long orderId) {
        InventoryReservation reservation = reservationRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada para el pedido " + orderId));

        if (reservation.getStatus() == ReservationStatus.RELEASED) {
            return new ReservationResponse(orderId, reservation.getStatus().name());
        }

        reservation.getItems().stream()
                .sorted(Comparator.comparing(InventoryReservationItem::getProductId))
                .forEach(item -> inventoryItemRepository.increment(item.getProductId(), item.getQuantity()));

        reservation.setStatus(ReservationStatus.RELEASED);
        return new ReservationResponse(orderId, ReservationStatus.RELEASED.name());
    }

    @Transactional
    public void onProductCreated(ProductCreatedEvent event) {
        initialize(new InventoryInitRequest(event.productId(), event.initialStock() == null ? 0 : event.initialStock()));
    }

    @Transactional
    public void onProductDeleted(ProductDeletedEvent event) {
        inventoryItemRepository.findByProductId(event.productId()).ifPresent(inventoryItemRepository::delete);
    }

    private ReservationResponse doReserve(ReservationRequest request) {
        List<ReservationItemRequest> items = request.items().stream()
                .sorted(Comparator.comparing(ReservationItemRequest::productId))
                .toList();

        try {
            for (ReservationItemRequest item : items) {
                inventoryItemRepository.findByProductId(item.productId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Inventario no encontrado para el producto " + item.productId()));

                int updated = inventoryItemRepository.decrementIfAvailable(item.productId(), item.quantity());
                if (updated == 0) {
                    throw new InsufficientStockException(
                            "Inventario insuficiente para el producto " + item.productId());
                }
            }

            InventoryReservation reservation = new InventoryReservation();
            reservation.setOrderId(request.orderId());
            reservation.setStatus(ReservationStatus.RESERVED);
            for (ReservationItemRequest item : items) {
                InventoryReservationItem reservationItem = new InventoryReservationItem();
                reservationItem.setProductId(item.productId());
                reservationItem.setQuantity(item.quantity());
                reservation.addItem(reservationItem);
            }
            reservationRepository.save(reservation);

            publish(KafkaTopics.INVENTORY_RESERVED, String.valueOf(request.orderId()),
                    new InventoryReservedEvent(UUID.randomUUID(), request.orderId(), Instant.now()));
            return new ReservationResponse(request.orderId(), ReservationStatus.RESERVED.name());
        } catch (InsufficientStockException | ResourceNotFoundException ex) {
            publish(KafkaTopics.INVENTORY_REJECTED, String.valueOf(request.orderId()),
                    new InventoryRejectedEvent(UUID.randomUUID(), request.orderId(), ex.getMessage(), Instant.now()));
            throw ex;
        }
    }

    private InventoryResponse toResponse(InventoryItem item) {
        return new InventoryResponse(item.getProductId(), item.getQuantity());
    }

    private void publish(String topic, String key, Object event) {
        try {
            kafkaTemplate.send(topic, key, event);
        } catch (Exception ignored) {
            // Inventory consistency is guaranteed by the database transaction.
        }
    }
}
