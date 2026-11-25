package com.example.E_commerce.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.E_commerce.models.InventoryTransaction;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findAllByOrderByCreatedAtDesc();

    List<InventoryTransaction> findByVariantIdOrderByCreatedAtDesc(Long variantId);

    List<InventoryTransaction> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    List<InventoryTransaction> findByVariantIdAndOrderIdOrderByCreatedAtDesc(Long variantId, Long orderId);
}
