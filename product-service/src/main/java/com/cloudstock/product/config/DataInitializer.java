package com.cloudstock.product.config;

import com.cloudstock.product.domain.Product;
import com.cloudstock.product.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;

@Configuration
@Profile("!test")
public class DataInitializer {

    @Bean
    CommandLineRunner seedProducts(ProductRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.save(product("SKU-001", "Teclado mecánico", "Teclado RGB switches brown", "189900.00"));
            repository.save(product("SKU-002", "Mouse inalámbrico", "Mouse ergonómico 2.4 GHz", "79900.00"));
            repository.save(product("SKU-003", "Monitor 27", "Monitor IPS 144 Hz", "899900.00"));
        };
    }

    private Product product(String sku, String name, String description, String price) {
        Product product = new Product();
        product.setSku(sku);
        product.setName(name);
        product.setDescription(description);
        product.setPrice(new BigDecimal(price));
        product.setActive(true);
        return product;
    }
}
