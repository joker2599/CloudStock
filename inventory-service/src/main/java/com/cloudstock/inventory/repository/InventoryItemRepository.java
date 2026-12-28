package com.cloudstock.inventory.repository;

import com.cloudstock.inventory.domain.InventoryItem;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findByProductId(Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InventoryItem i where i.productId = :productId")
    Optional<InventoryItem> findByProductIdForUpdate(@Param("productId") Long productId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update InventoryItem i
               set i.quantity = i.quantity - :quantity
             where i.productId = :productId
               and i.quantity >= :quantity
            """)
    int decrementIfAvailable(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update InventoryItem i
               set i.quantity = i.quantity + :quantity
             where i.productId = :productId
            """)
    int increment(@Param("productId") Long productId, @Param("quantity") int quantity);
}
