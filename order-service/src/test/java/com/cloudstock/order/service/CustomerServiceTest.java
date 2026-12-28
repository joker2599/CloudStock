package com.cloudstock.order.service;

import com.cloudstock.order.domain.Customer;
import com.cloudstock.order.dto.CustomerRequest;
import com.cloudstock.order.exception.BusinessException;
import com.cloudstock.order.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    @Test
    void createRejectsDuplicatedEmail() {
        when(customerRepository.existsByEmailIgnoreCase("ana.perez@example.com")).thenReturn(true);

        assertThrows(BusinessException.class, () -> customerService.create(
                new CustomerRequest("Ana", "ana.perez@example.com", "300", "Calle 1")
        ));
        verify(customerRepository, never()).save(any(Customer.class));
    }
}
