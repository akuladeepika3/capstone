package com.scalify.inventory.repository;

import com.scalify.inventory.domain.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findByProductId(Long productId);

    List<InventoryItem> findByAvailableQuantityLessThanEqual(Integer threshold);
}
