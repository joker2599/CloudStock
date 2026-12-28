package com.cloudstock.order.config;

import com.cloudstock.order.domain.Customer;
import com.cloudstock.order.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
public class DataInitializer {

    @Bean
    CommandLineRunner seedCustomers(CustomerRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.save(customer("Ana Pérez", "ana.perez@example.com", "3001112233", "Calle 10 #20-30"));
            repository.save(customer("Carlos Gómez", "carlos.gomez@example.com", "3004445566", "Carrera 15 #8-12"));
        };
    }

    private Customer customer(String name, String email, String phone, String address) {
        Customer customer = new Customer();
        customer.setName(name);
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setAddress(address);
        return customer;
    }
}
