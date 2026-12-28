package com.cloudstock.order.repository;

import com.cloudstock.order.domain.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<PurchaseOrder> findWithItemsById(Long id);

    @EntityGraph(attributePaths = {"customer", "items"})
    Page<PurchaseOrder> findByCustomerId(Long customerId, Pageable pageable);
}
