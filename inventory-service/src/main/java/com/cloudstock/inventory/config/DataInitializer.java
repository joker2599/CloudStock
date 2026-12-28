package com.cloudstock.inventory.config;

import com.cloudstock.inventory.domain.InventoryItem;
import com.cloudstock.inventory.repository.InventoryItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
public class DataInitializer {

    @Bean
    CommandLineRunner seedInventory(InventoryItemRepository repository) {
        return args -> {
            seed(repository, 1L, 50);
            seed(repository, 2L, 30);
            seed(repository, 3L, 20);
        };
    }

    private void seed(InventoryItemRepository repository, Long productId, int quantity) {
        if (repository.findByProductId(productId).isPresent()) {
            return;
        }
        InventoryItem item = new InventoryItem();
        item.setProductId(productId);
        item.setQuantity(quantity);
        repository.save(item);
    }
}
