package com.example.order_service.order.service;

import com.example.order_service.cart.dto.CartResponse;
import com.example.order_service.cart.service.CartService;
import com.example.order_service.order.dto.CreateOrderRequest;
import com.example.order_service.order.dto.OrderItemResponse;
import com.example.order_service.order.dto.OrderResponse;
import com.example.order_service.order.model.Order;
import com.example.order_service.order.model.OrderItem;
import com.example.order_service.order.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartService cartService;

    public OrderService(OrderRepository orderRepository,
                        CartService cartService) {
        this.orderRepository = orderRepository;
        this.cartService = cartService;
    }

    // создать заказ из корзины
    public OrderResponse createOrder(CreateOrderRequest request) {
        String userId = request.getUserId();

        // 1. получаем корзину
        CartResponse cart = cartService.getCart(userId);

        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty, cannot create order");
        }

        // 2. создаём Order
        Order order = new Order();
        order.setUserId(userId);
        order.setStatus("NEW");

        // 3. создаём OrderItem'ы
        List<OrderItem> items = cart.getItems().stream().map(ci -> {
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProductId(ci.getProductId());
            item.setQuantity(ci.getQuantity());
            // пока цена 0, позже подтянем цену из product-service
            item.setPrice(BigDecimal.ZERO);
            return item;
        }).collect(Collectors.toList());

        order.setItems(items);

        // 4. считаем totalPrice (пока все по 0 — потом допилим)
        BigDecimal total = items.stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        order.setTotalPrice(total);

        Order saved = orderRepository.save(order);

        // 5. очищаем корзину пользователя
        cartService.clearCart(userId);

        return toResponse(saved);
    }

    // все заказы пользователя
    public List<OrderResponse> getOrdersByUser(String userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // один заказ по id
    public OrderResponse getOrderById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found: " + id));
        return toResponse(order);
    }

    // маппер
    private OrderResponse toResponse(Order order) {
        OrderResponse resp = new OrderResponse();
        resp.setId(order.getId());
        resp.setUserId(order.getUserId());
        resp.setStatus(order.getStatus());
        resp.setTotalPrice(order.getTotalPrice());
        resp.setCreatedAt(order.getCreatedAt());
        resp.setUpdatedAt(order.getUpdatedAt());

        List<OrderItemResponse> itemResponses = order.getItems().stream().map(oi -> {
            OrderItemResponse r = new OrderItemResponse();
            r.setProductId(oi.getProductId());
            r.setQuantity(oi.getQuantity());
            r.setPrice(oi.getPrice());
            return r;
        }).collect(Collectors.toList());

        resp.setItems(itemResponses);
        return resp;
    }
}