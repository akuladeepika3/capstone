package com.scalify.product.controller;

import com.scalify.product.domain.Product;
import com.scalify.product.service.ProductService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public List<ProductResponse> listProducts(
            @org.springframework.web.bind.annotation.RequestParam(name = "q", required = false) String query,
            @org.springframework.web.bind.annotation.RequestParam(name = "category", required = false) String category
    ) {
        return productService.searchProducts(query, category).stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable("id") Long id) {
        return ProductResponse.from(productService.getProduct(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @Valid @RequestBody ProductService.CreateProductRequest request
    ) {
        assertAdmin(role);
        return ProductResponse.from(productService.createProduct(request));
    }

    @PatchMapping("/{id}/stock")
    public ProductResponse updateStock(
            @PathVariable("id") Long id,
            @RequestHeader(name = "X-User-Role", required = false) String role,
            @RequestBody UpdateStockRequest request
    ) {
        assertAdmin(role);
        return ProductResponse.from(productService.updateStock(id, request.availableQuantity()));
    }

    private void assertAdmin(String role) {
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new IllegalArgumentException("Admin role required");
        }
    }

    @ExceptionHandler({IllegalArgumentException.class, EntityNotFoundException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequest(RuntimeException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    public record ProductResponse(
            Long id,
            String sku,
            String name,
            String description,
            BigDecimal price,
            Integer availableQuantity,
            String category,
            boolean active
    ) {
        static ProductResponse from(Product product) {
            return new ProductResponse(
                    product.getId(),
                    product.getSku(),
                    product.getName(),
                    product.getDescription(),
                    product.getPrice(),
                    product.getAvailableQuantity(),
                    product.getCategory(),
                    product.isActive()
            );
        }
    }

    public record UpdateStockRequest(@Min(0) Integer availableQuantity) {
    }

    public record ErrorResponse(String message) {
    }
}
