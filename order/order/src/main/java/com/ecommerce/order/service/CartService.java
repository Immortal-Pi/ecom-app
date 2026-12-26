package com.ecommerce.order.service;

import com.ecommerce.order.client.ProductClient;
import com.ecommerce.order.client.UserClient;
import com.ecommerce.order.dto.CartItemRequest;
import com.ecommerce.order.dto.CartItemResponse;
import com.ecommerce.order.dto.ProductDTO;
import com.ecommerce.order.model.CartItem;
//import com.ecommerce.order.model.Product;
//import com.ecommerce.order.model.User;
import com.ecommerce.order.repository.CartItemRepository;
//import com.ecommerce.order.repository.ProductRepository;
//import com.ecommerce.order.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

//    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
//    private final UserRepository userRepository;
    private final UserClient userClient;
    private final ProductClient productClient;

    public boolean addToCart(Long userId, CartItemRequest request) {

//        //look for product
//        Optional<Product> productOpt=productRepository.findById(request.getProductId());
//        if (productOpt.isEmpty())
//            return false;
        Optional<ProductDTO> productOpt=productClient.getProduct(request.getProductId());
        if (productOpt.isEmpty())
            return false;

//
//        Product product = productOpt.get();
        ProductDTO product = productOpt.get();
        if (!Boolean.TRUE.equals(product.active()))  // if softdeleted
            return false;
//        if (product.getStockQuantity()<request.getQuantity())
//            return false;
        if (product.stockQuantity()<request.getQuantity())
            return false;
//
//        Optional<User> userOpt =userRepository.findById(Long.valueOf(userId));
//        if (userOpt.isEmpty())
//            return false;
        if (!userClient.userExists(userId))
            return false;
//
//        User user = userOpt.get();

        // if the item is already in the cart - update the existing quantity else add the item with quantity
        CartItem existingCartItem= cartItemRepository.findByUserIdAndProductId(userId,request.getProductId());
        if (existingCartItem!=null){
            // update the quantity
            int newQuantity = request.getQuantity() + existingCartItem.getQuantity();
//            if (newQuantity>product.getStockQuantity())
//                return false;
            if (newQuantity>product.stockQuantity())
                return false;
            existingCartItem.setQuantity(newQuantity);
//            existingCartItem.setPrice(product.getPrice().multiply(BigDecimal.valueOf(existingCartItem.getQuantity())));
            existingCartItem.setPrice((product.price().multiply(BigDecimal.valueOf(newQuantity))));
//            existingCartItem.setPrice(BigDecimal.valueOf(1000.00));
            cartItemRepository.save(existingCartItem);

        }else {
            // create a new cart item
            CartItem cartItem= new CartItem();
            cartItem.setUserId(userId);
            cartItem.setProductId(request.getProductId());
            cartItem.setQuantity(request.getQuantity());
//            cartItem.setPrice(product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
//            cartItem.setPrice(BigDecimal.valueOf(1000.00));
            cartItem.setPrice(product.price().multiply(BigDecimal.valueOf(request.getQuantity())));
            cartItemRepository.save(cartItem);

        }
        return true;
    }

    public boolean deleteItemFromCart(Long userId, Long productId) {
        //look for product
//        Optional<Product> productOpt=productRepository.findById(productId);
//
//        Optional<User> userOpt =userRepository.findById(Long.valueOf(userId));
        CartItem cartItem=cartItemRepository.findByUserIdAndProductId(userId,productId);
        if (cartItem != null){
           cartItemRepository.delete(cartItem);
           return true;
        }
        return false;

    }

    public List<CartItemResponse> fetchallItems(Long userId) {
//        return userRepository.findById(userId)
//                .map(user -> cartItemRepository.findByUser(user).stream()
//                        .map(this::mapToCartItemResponse)
//                        .toList());
        return cartItemRepository.findByUserId(userId).stream()
                        .map(this::mapToCartItemResponse)
                        .toList();



    }

    private CartItemResponse mapToCartItemResponse(CartItem cartItem) {
        CartItemResponse cartItemResponse = new CartItemResponse();
        cartItemResponse.setId(cartItem.getId());
        cartItemResponse.setProductId(cartItem.getProductId());
        cartItemResponse.setQuantity(cartItem.getQuantity());
        cartItemResponse.setPrice(cartItem.getPrice());
        cartItemResponse.setUserId(cartItem.getUserId());
        return cartItemResponse;
    }

    public void clearCart(Long userId) {

            cartItemRepository.deleteByUserId(userId);
    }
}
