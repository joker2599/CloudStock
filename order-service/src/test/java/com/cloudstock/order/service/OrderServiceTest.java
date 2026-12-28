package com.cloudstock.order.service;

import com.cloudstock.order.client.InventoryClient;
import com.cloudstock.order.client.ProductClient;
import com.cloudstock.order.domain.Customer;
import com.cloudstock.order.domain.PurchaseOrder;
import com.cloudstock.order.dto.OrderItemRequest;
import com.cloudstock.order.dto.OrderRequest;
import com.cloudstock.order.dto.OrderResponse;
import com.cloudstock.order.dto.ProductView;
import com.cloudstock.order.exception.BusinessException;
import com.cloudstock.order.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private PurchaseOrderRepository orderRepository;
    @Mock
    private CustomerService customerService;
    @Mock
    private ProductClient productClient;
    @Mock
    private InventoryClient inventoryClient;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private OrderService orderService;

    @Test
    void createCalculatesTotalAndReservesInventory() {
        Customer customer = new Customer();
        setCustomerId(customer, 1L);
        customer.setName("Ana Pérez");
        when(customerService.find(1L)).thenReturn(customer);
        when(productClient.getProduct(1L)).thenReturn(new ProductView(1L, "SKU-001", "Teclado", new BigDecimal("100.00"), 10, true));
        when(productClient.getProduct(2L)).thenReturn(new ProductView(2L, "SKU-002", "Mouse", new BigDecimal("50.00"), 10, true));
        when(orderRepository.saveAndFlush(any(PurchaseOrder.class))).thenAnswer(invocation -> {
            PurchaseOrder order = invocation.getArgument(0);
            setOrderId(order, 77L);
            return order;
        });
        doNothing().when(inventoryClient).reserve(eq(77L), anyList());

        OrderResponse response = orderService.create(new OrderRequest(1L, List.of(
                new OrderItemRequest(1L, 2),
                new OrderItemRequest(2L, 1)
        )));

        assertEquals(new BigDecimal("250.00"), response.total());
        assertEquals("CONFIRMADO", response.estado());
        verify(inventoryClient).reserve(eq(77L), anyList());
    }

    @Test
    void createRejectsQuantityAboveAvailableStock() {
        Customer customer = new Customer();
        setCustomerId(customer, 1L);
        when(customerService.find(1L)).thenReturn(customer);
        when(productClient.getProduct(1L)).thenReturn(new ProductView(1L, "SKU-001", "Teclado", new BigDecimal("100.00"), 1, true));

        assertThrows(BusinessException.class, () -> orderService.create(
                new OrderRequest(1L, List.of(new OrderItemRequest(1L, 5)))
        ));
    }

    private void setCustomerId(Customer customer, Long id) {
        setField(customer, "id", id);
    }

    private void setOrderId(PurchaseOrder order, Long id) {
        setField(order, "id", id);
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
