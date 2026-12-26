package com.ecommerce.order.dto;

//import com.app.ecom.models.Product;
//import com.app.ecom.models.User;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CartItemResponse {

    private Long id;
    private Long userId;
    private Long productId;
    private Integer quantity;
    private BigDecimal price;
}
