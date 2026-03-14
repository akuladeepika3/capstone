package com.scalify.inventory.service;

import com.scalify.inventory.domain.InventoryItem;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InventoryServiceTest {

    @Test
    void shouldRecalculateAvailableQuantity() {
        InventoryItem item = new InventoryItem(1L, "BLR-1", 15, 3, 12, Instant.now());
        item.adjustInventory(20, 5);
        assertEquals(20, item.getTotalQuantity());
        assertEquals(5, item.getReservedQuantity());
        assertEquals(15, item.getAvailableQuantity());
    }
}
