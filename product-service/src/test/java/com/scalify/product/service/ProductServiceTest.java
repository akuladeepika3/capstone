package com.scalify.product.service;

import com.scalify.product.domain.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductServiceTest {

    @Test
    void shouldUpdateStockOnDomainObject() {
        Product product = new Product("SKU-1", "Laptop", "High-end laptop", new BigDecimal("1200.00"), 4, "Electronics", true, Instant.now());

        product.updateStock(9);

        assertEquals(9, product.getAvailableQuantity());
        assertEquals("Laptop", product.getName());
    }
}
