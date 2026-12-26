package com.ecommerce.order.service;

import com.ecommerce.order.client.ProductClient;
import com.ecommerce.order.client.UserClient;
import com.ecommerce.order.dto.CartItemResponse;
import com.ecommerce.order.dto.OrderItemDTO;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.model.*;
import com.ecommerce.order.repository.OrderRepository;
//import com.ecommerce.order.repository.UserRepository;
import com.ecommerce.order.model.Order;
import com.ecommerce.order.model.OrderItem;
import com.ecommerce.order.model.OrderStatus;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final CartService cartService;
//    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final UserClient userClient;
    private final ProductClient productClient;
    @Transactional
    public Optional<OrderResponse> createOrder(Long userId) {

        //Validate for cart items
        List<CartItemResponse> cartItems= cartService.fetchallItems(userId);
        if (cartItems.isEmpty()){
            return Optional.empty();
        }
        //validate user
        if (!userClient.userExists(userId)){
            return Optional.empty();
        }

        List<CartItemResponse> reduced= new ArrayList<>();
        try{
            for (CartItemResponse item: cartItems) {
                if (!productClient.reduceStock(item.getProductId(), item.getQuantity())){
                   restoreStock(reduced);
                   return Optional.empty();
                }
                reduced.add(item);
            }
            // calculate total price
            BigDecimal totalPrice=cartItems.stream()
                    .map(CartItemResponse::getPrice)
                    .reduce(BigDecimal.ZERO,BigDecimal::add);

            // create order
            Order order = new Order();
            order.setUserId(userId);
            order.setStatus(OrderStatus.CONFIRMED);
            order.setTotalAmount(totalPrice);
            List<OrderItem> orderItems = cartItems.stream()
                    .map(item-> new OrderItem(
                            null,
                            item.getProductId(),
                            item.getQuantity(),
                            item.getPrice(),
                            order
                    ))
                    .toList();
            order.setItems(orderItems);
            Order savedOrder = orderRepository.save(order);

            // clear the cart
            cartService.clearCart(userId);

            return Optional.of(mapToOrderResponse(savedOrder));
        }catch (RuntimeException e){
            restoreStock(reduced);
            throw e;
        }


    }

    private OrderResponse mapToOrderResponse(Order savedOrder) {
        return new OrderResponse(
                savedOrder.getId(),
                savedOrder.getTotalAmount(),
                savedOrder.getStatus(),
                savedOrder.getItems().stream()
                        .map(orderItem -> new OrderItemDTO(
                                orderItem.getId(),
                                orderItem.getProductId(),
                                orderItem.getQuantity(),
                                orderItem.getPrice(),
                                orderItem.getPrice()
                        )).toList(),
                savedOrder.getCreatedAt(),
                savedOrder.getUpdatedAt()
        );
    }

    private void  restoreStock(List<CartItemResponse> items){
        for (CartItemResponse item: items){
            try{
                productClient.restoreStock(item.getProductId(),item.getQuantity());
            } catch (RuntimeException e){
                System.err.println("Could not restore stock for product " + item.getProductId());
            }
        }
    }

}
