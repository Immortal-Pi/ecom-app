package com.app.ecom.repository;

import com.app.ecom.dto.ProductResponse;
import com.app.ecom.models.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product,Long> {
    List<Product> findByActiveTrue();

    @Query("SELECT p FROM products p where p.active = true and p.stockQuantity >0 AND LOWER(p.name) LIKE LOWER (CONCAT('%',:keyword,'%'))")
    List<Product> searchProducts(String keyword);
}
