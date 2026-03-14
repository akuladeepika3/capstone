package com.scalify.product.service;

import com.scalify.product.domain.Product;
import com.scalify.product.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Cacheable("productCatalog")
    @Transactional(readOnly = true)
    public List<Product> listProducts() {
        return productRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Product> searchProducts(String query, String category) {
        if ((query == null || query.isBlank()) && (category == null || category.isBlank())) {
            return listProducts();
        }
        return productRepository.search(query == null ? null : query.trim(), category == null ? null : category.trim());
    }

    @Cacheable(value = "products", key = "#productId")
    @Transactional(readOnly = true)
    public Product getProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Product not found: " + productId));
    }

    @Transactional
    @CacheEvict(value = {"productCatalog", "products"}, allEntries = true)
    public Product createProduct(CreateProductRequest request) {
        Product product = new Product(
                request.sku().trim().toUpperCase(),
                request.name().trim(),
                request.description().trim(),
                request.price(),
                request.availableQuantity(),
                request.category().trim(),
                true,
                Instant.now()
        );
        return productRepository.save(product);
    }

    @Transactional
    @CacheEvict(value = {"productCatalog", "products"}, allEntries = true)
    public Product updateStock(Long productId, Integer availableQuantity) {
        Product product = getProduct(productId);
        product.updateStock(availableQuantity);
        return productRepository.save(product);
    }

    public record CreateProductRequest(
            @NotBlank String sku,
            @NotBlank String name,
            @NotBlank String description,
            @NotNull BigDecimal price,
            @NotNull @Min(0) Integer availableQuantity,
            @NotBlank String category
    ) {
    }
}
