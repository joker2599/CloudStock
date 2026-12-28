package com.cloudstock.order.service;

import com.cloudstock.order.domain.Customer;
import com.cloudstock.order.dto.CustomerRequest;
import com.cloudstock.order.dto.CustomerResponse;
import com.cloudstock.order.exception.BusinessException;
import com.cloudstock.order.exception.ResourceNotFoundException;
import com.cloudstock.order.repository.CustomerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse create(CustomerRequest request) {
        if (customerRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Ya existe un cliente con el correo " + request.email());
        }
        Customer customer = new Customer();
        apply(customer, request);
        return toResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        return toResponse(find(id));
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> list(Pageable pageable) {
        return customerRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional
    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = find(id);
        if (customerRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id)) {
            throw new BusinessException("Ya existe un cliente con el correo " + request.email());
        }
        apply(customer, request);
        return toResponse(customer);
    }

    public Customer find(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado: " + id));
    }

    private void apply(Customer customer, CustomerRequest request) {
        customer.setName(request.nombre());
        customer.setEmail(request.email().trim().toLowerCase());
        customer.setPhone(request.telefono());
        customer.setAddress(request.direccion());
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getAddress()
        );
    }
}
