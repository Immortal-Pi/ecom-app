package com.ecommerce.order.dto;

import java.math.BigDecimal;

public record ProductDTO(BigDecimal price, Integer stockQuantity, Boolean active) {}
//
//public class ProductDTO {
//}
