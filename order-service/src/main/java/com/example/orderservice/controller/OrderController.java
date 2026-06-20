package com.example.orderservice.controller;

import com.example.orderservice.domain.Order;
import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.dto.OrderResponse;
import com.example.orderservice.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(@RequestBody OrderRequest request,
                                                     @RequestParam(required = false) String overrideOrderId) {
        
        String orderIdToUse = overrideOrderId;
        if (orderIdToUse == null) {
            orderIdToUse = request.getOrderId();
        }
        Order order = orderService.createOrder(request, orderIdToUse);
        
        OrderResponse response = new OrderResponse();
        response.setOrderId(order.getId());
        response.setStatus(order.getStatus().name());
        response.setMessage("Order creation process initiated.");
        
        return ResponseEntity.accepted().body(response);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String orderId) {
        Optional<Order> orderOpt = orderService.getOrder(orderId);
        
        if (orderOpt.isPresent()) {
            Order order = orderOpt.get();
            OrderResponse response = new OrderResponse();
            response.setOrderId(order.getId());
            response.setStatus(order.getStatus().name());
            response.setAmount(order.getUnitPrice() * order.getQuantity());
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.notFound().build();
        }
    }
}
