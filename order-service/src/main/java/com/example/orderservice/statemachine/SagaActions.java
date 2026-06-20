package com.example.orderservice.statemachine;

import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.statemachine.StateContext;
import org.springframework.statemachine.action.Action;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.messaging.support.MessageBuilder;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Component
public class SagaActions {

    private static final Logger log = LoggerFactory.getLogger(SagaActions.class);

    private final RestTemplate restTemplate;
    private final OrderRepository orderRepository;

    @Value("${app.services.payment.url}")
    private String paymentServiceUrl;

    @Value("${app.services.inventory.url}")
    private String inventoryServiceUrl;

    public SagaActions(RestTemplate restTemplate, OrderRepository orderRepository) {
        this.restTemplate = restTemplate;
        this.orderRepository = orderRepository;
    }

    public Action<OrderState, OrderEvent> paymentAction() {
        return context -> {
            String orderId = context.getStateMachine().getId();
            log.info("Executing Payment Action for Order: {}", orderId);

            Map<String, Object> request = new HashMap<>();
            request.put("orderId", orderId);
            
            Order order = orderRepository.findById(orderId).orElse(null);
            if (order != null) {
                request.put("amount", order.getQuantity() * order.getUnitPrice());
            }

            try {
                ResponseEntity<String> response = restTemplate.postForEntity(paymentServiceUrl + "/api/payments", request, String.class);
                if (response.getStatusCode().is2xxSuccessful()) {
                    context.getStateMachine().sendEvent(Mono.just(MessageBuilder.withPayload(OrderEvent.PAYMENT_SUCCESS).build())).subscribe();
                } else {
                    context.getStateMachine().sendEvent(Mono.just(MessageBuilder.withPayload(OrderEvent.PAYMENT_FAILED).build())).subscribe();
                }
            } catch (Exception e) {
                log.error("Payment Service call failed for order {}", orderId, e);
                context.getStateMachine().sendEvent(Mono.just(MessageBuilder.withPayload(OrderEvent.PAYMENT_FAILED).build())).subscribe();
            }
        };
    }

    public Action<OrderState, OrderEvent> inventoryAction() {
        return context -> {
            String orderId = context.getStateMachine().getId();
            log.info("Executing Inventory Action for Order: {}", orderId);

            Map<String, Object> request = new HashMap<>();
            request.put("orderId", orderId);
            
            Order order = orderRepository.findById(orderId).orElse(null);
            if (order != null) {
                request.put("productId", order.getProductId());
                request.put("quantity", order.getQuantity());
            }

            try {
                ResponseEntity<String> response = restTemplate.postForEntity(inventoryServiceUrl + "/api/inventory", request, String.class);
                if (response.getStatusCode().is2xxSuccessful()) {
                    context.getStateMachine().sendEvent(Mono.just(MessageBuilder.withPayload(OrderEvent.INVENTORY_SUCCESS).build())).subscribe();
                } else {
                    context.getStateMachine().sendEvent(Mono.just(MessageBuilder.withPayload(OrderEvent.INVENTORY_FAILED).build())).subscribe();
                }
            } catch (Exception e) {
                log.error("Inventory Service call failed for order {}", orderId, e);
                context.getStateMachine().sendEvent(Mono.just(MessageBuilder.withPayload(OrderEvent.INVENTORY_FAILED).build())).subscribe();
            }
        };
    }

    public Action<OrderState, OrderEvent> paymentCompensationAction() {
        return context -> {
            String orderId = context.getStateMachine().getId();
            log.info("Executing Payment Compensation Action for Order: {}", orderId);

            Map<String, Object> request = new HashMap<>();
            request.put("orderId", orderId);

            try {
                restTemplate.postForEntity(paymentServiceUrl + "/api/payments/cancel", request, String.class);
                log.info("Payment compensated for order {}", orderId);
            } catch (Exception e) {
                log.error("Payment Compensation call failed for order {}", orderId, e);
            }
        };
    }
}
