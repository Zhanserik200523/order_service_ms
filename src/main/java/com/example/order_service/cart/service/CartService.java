package com.example.order_service.cart.service;

import com.example.order_service.cart.dto.AddToCartRequest;
import com.example.order_service.cart.dto.CartResponse;
import com.example.order_service.cart.model.Cart;
import com.example.order_service.cart.model.CartItem;
import com.example.order_service.cart.repository.CartRepository;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

@Service
public class CartService {

    private final CartRepository cartRepository;

    public CartService(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    public CartResponse addToCart(AddToCartRequest request) {
        Cart cart = cartRepository.findById(request.getUserId())
                .orElseGet(() -> new Cart(request.getUserId()));

        CartItem existing = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(request.getProductId()))
                .findFirst()
                .orElse(null);

        if (existing == null) {
            cart.getItems().add(new CartItem(request.getProductId(), request.getQuantity()));
        } else {
            existing.setQuantity(existing.getQuantity() + request.getQuantity());
        }

        Cart saved = cartRepository.save(cart);
        return toResponse(saved);
    }

    public CartResponse getCart(String userId) {
        Cart cart = cartRepository.findById(userId)
                .orElseGet(() -> new Cart(userId));
        return toResponse(cart);
    }

    public CartResponse removeItem(String userId, Long productId) {
        Cart cart = cartRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Cart not found for user: " + userId));

        cart.getItems().removeIf(i -> i.getProductId().equals(productId));

        Cart saved = cartRepository.save(cart);
        return toResponse(saved);
    }

    public void clearCart(String userId) {
        cartRepository.deleteById(userId);
    }

    private CartResponse toResponse(Cart cart) {
        CartResponse resp = new CartResponse();
        resp.setUserId(cart.getUserId());
        resp.setItems(
                cart.getItems().stream()
                        .map(i -> {
                            CartResponse.CartItemDto dto = new CartResponse.CartItemDto();
                            dto.setProductId(i.getProductId());
                            dto.setQuantity(i.getQuantity());
                            return dto;
                        })
                        .collect(Collectors.toList())
        );
        return resp;
    }
}
