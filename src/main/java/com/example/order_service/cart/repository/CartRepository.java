package com.example.order_service.cart.repository;


import com.example.order_service.cart.model.Cart;
import org.springframework.data.repository.CrudRepository;

public interface CartRepository extends CrudRepository<Cart, String> {
}
