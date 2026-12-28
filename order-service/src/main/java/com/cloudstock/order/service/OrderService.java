package com.cloudstock.order.service;

import com.cloudstock.common.event.KafkaTopics;
import com.cloudstock.common.event.OrderConfirmedEvent;
import com.cloudstock.common.event.OrderItemEvent;
import com.cloudstock.order.client.InventoryClient;
import com.cloudstock.order.client.ProductClient;
import com.cloudstock.order.domain.Customer;
import com.cloudstock.order.domain.OrderItem;
import com.cloudstock.order.domain.OrderStatus;
import com.cloudstock.order.domain.PurchaseOrder;
import com.cloudstock.order.dto.OrderItemRequest;
import com.cloudstock.order.dto.OrderItemResponse;
import com.cloudstock.order.dto.OrderRequest;
import com.cloudstock.order.dto.OrderResponse;
import com.cloudstock.order.dto.ProductView;
import com.cloudstock.order.exception.BusinessException;
import com.cloudstock.order.exception.ResourceNotFoundException;
import com.cloudstock.order.repository.PurchaseOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final PurchaseOrderRepository orderRepository;
    private final CustomerService customerService;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public OrderService(
            PurchaseOrderRepository orderRepository,
            CustomerService customerService,
            ProductClient productClient,
            InventoryClient inventoryClient,
            KafkaTemplate<String, Object> kafkaTemplate
    ) {
        this.orderRepository = orderRepository;
        this.customerService = customerService;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        Customer customer = customerService.find(request.clienteId());
        List<PreparedItem> preparedItems = prepareItems(request.items());

        PurchaseOrder order = new PurchaseOrder();
        order.setCustomer(customer);
        order.setStatus(OrderStatus.CONFIRMADO);
        order.setTotal(preparedItems.stream()
                .map(PreparedItem::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        for (PreparedItem prepared : preparedItems) {
            OrderItem item = new OrderItem();
            item.setProductId(prepared.productId());
            item.setProductName(prepared.productName());
            item.setQuantity(prepared.quantity());
            item.setUnitPrice(prepared.unitPrice());
            item.setSubtotal(prepared.subtotal());
            order.addItem(item);
        }

        PurchaseOrder saved = orderRepository.saveAndFlush(order);
        boolean reserved = false;

        try {
            inventoryClient.reserve(saved.getId(), request.items());
            reserved = true;
            publishConfirmed(saved);
            return toResponse(saved);
        } catch (RuntimeException ex) {
            if (reserved) {
                inventoryClient.release(saved.getId());
            }
            orderRepository.delete(saved);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long id) {
        PurchaseOrder order = orderRepository.findWithItemsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado: " + id));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> historyByCustomer(Long customerId, Pageable pageable) {
        customerService.find(customerId);
        return orderRepository.findByCustomerId(customerId, pageable).map(this::toResponse);
    }

    private List<PreparedItem> prepareItems(List<OrderItemRequest> items) {
        List<PreparedItem> prepared = new ArrayList<>();
        for (OrderItemRequest item : items) {
            ProductView product = productClient.getProduct(item.productoId());
            if (product == null || !product.activo()) {
                throw new BusinessException("El producto " + item.productoId() + " no está disponible");
            }
            if (product.precio() == null || product.precio().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("El producto " + item.productoId() + " tiene un precio inválido");
            }
            if (product.stock() != null && item.cantidad() > product.stock()) {
                throw new BusinessException("Cantidad superior al inventario disponible para el producto " + item.productoId());
            }
            BigDecimal subtotal = product.precio().multiply(BigDecimal.valueOf(item.cantidad()));
            prepared.add(new PreparedItem(product.id(), product.nombre(), item.cantidad(), product.precio(), subtotal));
        }
        return prepared;
    }

    private void publishConfirmed(PurchaseOrder order) {
        List<OrderItemEvent> items = order.getItems().stream()
                .map(item -> new OrderItemEvent(item.getProductId(), item.getQuantity(), item.getUnitPrice(), item.getSubtotal()))
                .toList();
        try {
            kafkaTemplate.send(
                    KafkaTopics.ORDER_CONFIRMED,
                    String.valueOf(order.getId()),
                    new OrderConfirmedEvent(
                            UUID.randomUUID(),
                            order.getId(),
                            order.getCustomer().getId(),
                            order.getTotal(),
                            items,
                            Instant.now()
                    )
            );
        } catch (Exception ex) {
            log.warn("No fue posible publicar OrderConfirmed para el pedido {}: {}", order.getId(), ex.getMessage());
        }
    }

    private OrderResponse toResponse(PurchaseOrder order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProductId(),
                        item.getProductName(),
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getSubtotal()
                ))
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                order.getStatus().name(),
                order.getTotal(),
                order.getCreatedAt(),
                items
        );
    }

    private record PreparedItem(
            Long productId,
            String productName,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {
    }
}
