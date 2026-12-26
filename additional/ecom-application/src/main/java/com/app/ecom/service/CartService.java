package com.app.ecom.service;

import com.app.ecom.dto.AddressDTO;
import com.app.ecom.dto.CartItemRequest;
import com.app.ecom.dto.CartItemResponse;
import com.app.ecom.dto.UserResponse;
import com.app.ecom.models.CartItem;
import com.app.ecom.models.Product;
import com.app.ecom.models.User;
import com.app.ecom.repository.CartItemRepository;
import com.app.ecom.repository.ProductRepository;
import com.app.ecom.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class CartService {

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;

    public boolean addToCart(String userId, CartItemRequest request) {

        //look for product
        Optional<Product> productOpt=productRepository.findById(request.getProductId());
        if (productOpt.isEmpty())
            return false;

        Product product = productOpt.get();
        if (product.getStockQuantity()<request.getQuantity())
            return false;

        Optional<User> userOpt =userRepository.findById(Long.valueOf(userId));
        if (userOpt.isEmpty())
            return false;

        User user = userOpt.get();

        // if the item is already in the cart - update the existing quantity else add the item with quantity
        CartItem existingCartItem= cartItemRepository.findByUserAndProduct(user,product);
        if (existingCartItem!=null){
            // update the quantity
            int newQuantity = request.getQuantity() + existingCartItem.getQuantity();
            if (newQuantity>product.getStockQuantity())
                return false;
            existingCartItem.setQuantity(newQuantity);
            existingCartItem.setPrice(product.getPrice().multiply(BigDecimal.valueOf(existingCartItem.getQuantity())));
            cartItemRepository.save(existingCartItem);

        }else {
            // create a new cart item
            CartItem cartItem= new CartItem();
            cartItem.setUser(user);
            cartItem.setProduct(product);
            cartItem.setQuantity(request.getQuantity());
            cartItem.setPrice(product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity())));
            cartItemRepository.save(cartItem);

        }
        return true;
    }

    public boolean deleteItemFromCart(String userId, Long productId) {
        //look for product
        Optional<Product> productOpt=productRepository.findById(productId);

        Optional<User> userOpt =userRepository.findById(Long.valueOf(userId));

        if (productOpt.isPresent() && userOpt.isPresent()){
           cartItemRepository.deleteByUserAndProduct(userOpt.get(),productOpt.get());
           return true;
        }
        return false;

    }

    public Optional<List<CartItemResponse>> fetchallItems(String userId) {
        return userRepository.findById(Long.valueOf(userId))
                .map(user -> cartItemRepository.findByUser(user).stream()
                        .map(this::mapToCartItemResponse)
                        .toList());



    }

    private CartItemResponse mapToCartItemResponse(CartItem cartItem) {
        CartItemResponse cartItemResponse = new CartItemResponse();
        cartItemResponse.setId(cartItem.getId());
        cartItemResponse.setProduct(cartItem.getProduct());
        cartItemResponse.setQuantity(cartItem.getQuantity());
        cartItemResponse.setPrice(cartItem.getPrice());
        cartItemResponse.setUser(cartItem.getUser());
        return cartItemResponse;
    }

    public void clearCart(String userId) {
        userRepository.findById(Long.valueOf(userId)).ifPresent(user -> {
            cartItemRepository.deleteByUser(user);
        });
    }
}
