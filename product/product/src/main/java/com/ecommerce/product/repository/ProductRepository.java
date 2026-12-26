package com.ecommerce.product.repository;

import com.ecommerce.product.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product,Long> {
    List<Product> findByActiveTrue();

    @Query("SELECT p FROM products p where p.active = true and p.stockQuantity >0 AND LOWER(p.name) LIKE LOWER (CONCAT('%',:keyword,'%'))")
    List<Product> searchProducts(String keyword);

    @Modifying
    @Query("UPDATE products p SET p.stockQuantity=p.stockQuantity-:quantity " +
    "where p.id =:id AND p.active=true AND p.stockQuantity>= :quantity")
    int reduceStock(Long id, Integer quantity);

    @Modifying
    @Query("UPDATE products p SET p.stockQuantity=p.stockQuantity+ :quantity WHERE p.id= :id")
    int restoreStock(Long id, Integer quantity);

}
