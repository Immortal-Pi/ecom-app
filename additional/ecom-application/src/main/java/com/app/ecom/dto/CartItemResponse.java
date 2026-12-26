package com.app.ecom.dto;

import com.app.ecom.models.Product;
import com.app.ecom.models.User;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartItemResponse {

    private Long id;
    private User user;
    private Product product;
    private Integer quantity;
    private BigDecimal price;
}
