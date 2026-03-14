package com.scalify.inventory.controller;

import com.scalify.inventory.domain.InventoryItem;
import com.scalify.inventory.service.InventoryService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<InventoryResponse> listInventory(@RequestParam(name = "lowStockThreshold", required = false) Integer lowStockThreshold) {
        return inventoryService.listInventory(lowStockThreshold).stream().map(InventoryResponse::from).toList();
    }

    @GetMapping("/product/{productId}")
    public InventoryResponse getByProductId(@PathVariable("productId") Long productId) {
        return InventoryResponse.from(inventoryService.getByProductId(productId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryResponse upsertInventory(
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @Valid @RequestBody InventoryService.UpsertInventoryRequest request
    ) {
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Admin role required");
        }
        return InventoryResponse.from(inventoryService.upsert(request));
    }

    @ExceptionHandler({IllegalArgumentException.class, EntityNotFoundException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleException(RuntimeException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    public record InventoryResponse(
            Long id,
            Long productId,
            String warehouseCode,
            Integer totalQuantity,
            Integer reservedQuantity,
            Integer availableQuantity,
            Instant updatedAt
    ) {
        static InventoryResponse from(InventoryItem item) {
            return new InventoryResponse(
                    item.getId(),
                    item.getProductId(),
                    item.getWarehouseCode(),
                    item.getTotalQuantity(),
                    item.getReservedQuantity(),
                    item.getAvailableQuantity(),
                    item.getUpdatedAt()
            );
        }
    }

    public record ErrorResponse(String message) {
    }
}
