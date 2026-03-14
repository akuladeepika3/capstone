package com.scalify.inventory.service;

import com.scalify.inventory.domain.InventoryItem;
import com.scalify.inventory.repository.InventoryItemRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class InventoryService {

    private final InventoryItemRepository inventoryItemRepository;

    public InventoryService(InventoryItemRepository inventoryItemRepository) {
        this.inventoryItemRepository = inventoryItemRepository;
    }

    @Transactional
    @CacheEvict(value = "inventory", allEntries = true)
    public InventoryItem upsert(UpsertInventoryRequest request) {
        InventoryItem item = inventoryItemRepository.findByProductId(request.productId())
                .orElseGet(() -> new InventoryItem(
                        request.productId(),
                        request.warehouseCode().trim().toUpperCase(),
                        request.totalQuantity(),
                        request.reservedQuantity(),
                        Math.max(0, request.totalQuantity() - request.reservedQuantity()),
                        Instant.now()
                ));
        item.adjustInventory(request.totalQuantity(), request.reservedQuantity());
        return inventoryItemRepository.save(item);
    }

    @Cacheable(value = "inventory", key = "#productId")
    @Transactional(readOnly = true)
    public InventoryItem getByProductId(Long productId) {
        return inventoryItemRepository.findByProductId(productId)
                .orElseThrow(() -> new EntityNotFoundException("Inventory not found for product " + productId));
    }

    @Transactional(readOnly = true)
    public List<InventoryItem> listInventory(Integer lowStockThreshold) {
        if (lowStockThreshold != null) {
            return inventoryItemRepository.findByAvailableQuantityLessThanEqual(lowStockThreshold);
        }
        return inventoryItemRepository.findAll();
    }

    public record UpsertInventoryRequest(
            @NotNull Long productId,
            @NotBlank String warehouseCode,
            @NotNull @Min(0) Integer totalQuantity,
            @NotNull @Min(0) Integer reservedQuantity
    ) {
    }
}
