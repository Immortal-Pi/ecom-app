package com.ecommerce.order.controller;


import com.ecommerce.order.dto.CartItemRequest;
import com.ecommerce.order.dto.CartItemResponse;
import com.ecommerce.order.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @PostMapping
    public ResponseEntity<String> addToCart(
            @RequestHeader("X-User-ID") Long userId,
            @Valid @RequestBody CartItemRequest request){
        if (!cartService.addToCart(userId,request)){
            return ResponseEntity.badRequest().body("Product Out of Stock/Not found or User not found");
        }
        return  ResponseEntity.status(HttpStatus.CREATED).body("Added Items to Cart");
    }

    @DeleteMapping("/items/{productId}")
    public ResponseEntity<String> removeFromCart(
            @RequestHeader("X-User-ID") Long userId,
            @PathVariable Long productId){
        boolean deleted = cartService.deleteItemFromCart(userId,productId);
        return deleted? ResponseEntity.noContent().build()
                :ResponseEntity.notFound().build();
//        if (!cartService.deleteItemFromCart(userId,productId)){
//            return ResponseEntity.badRequest().body("Product Not found or User not found");
//        }
//        return  ResponseEntity.status(HttpStatus.CREATED).body("Removed Item from the Cart");
//        )
    }

    @GetMapping()
    public ResponseEntity<List<CartItemResponse>> fetchallItems(@RequestHeader("X-User-ID") Long userId){
//        return cartService.fetchallItems(userId)
//                .map(ResponseEntity::ok)
//                .orElseGet(()->ResponseEntity.notFound().build());
        return ResponseEntity.ok(cartService.fetchallItems(userId));
    }
}
