package com.scalify.product.repository;

import com.scalify.product.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("""
            select p from Product p
            where (:query is null or :query = '' or lower(p.name) like lower(concat('%', :query, '%'))
                or lower(p.description) like lower(concat('%', :query, '%'))
                or lower(p.sku) like lower(concat('%', :query, '%')))
              and (:category is null or :category = '' or lower(p.category) = lower(:category))
            order by p.updatedAt desc
            """)
    List<Product> search(@Param("query") String query, @Param("category") String category);
}
