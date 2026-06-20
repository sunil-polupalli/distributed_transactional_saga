package com.example.orderservice.service;

import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.OrderStatus;
import com.example.orderservice.dto.OrderRequest;
import com.example.orderservice.repository.OrderRepository;
import com.example.orderservice.statemachine.OrderEvent;
import com.example.orderservice.statemachine.OrderState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.config.StateMachineFactory;
import org.springframework.statemachine.persist.StateMachinePersister;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final OrderRepository orderRepository;
    private final StateMachineFactory<OrderState, OrderEvent> stateMachineFactory;
    private final StateMachinePersister<OrderState, OrderEvent, String> stateMachinePersister;
    private final OrderStateChangeInterceptor orderStateChangeInterceptor;

    public OrderService(OrderRepository orderRepository,
                        StateMachineFactory<OrderState, OrderEvent> stateMachineFactory,
                        StateMachinePersister<OrderState, OrderEvent, String> stateMachinePersister,
                        OrderStateChangeInterceptor orderStateChangeInterceptor) {
        this.orderRepository = orderRepository;
        this.stateMachineFactory = stateMachineFactory;
        this.stateMachinePersister = stateMachinePersister;
        this.orderStateChangeInterceptor = orderStateChangeInterceptor;
    }

    @Transactional
    public Order createOrder(OrderRequest request, String overrideOrderId) {
        String orderId = overrideOrderId != null ? overrideOrderId : UUID.randomUUID().toString();
        
        Order order = new Order();
        order.setId(orderId);
        order.setCustomerId(request.getCustomerId());
        order.setProductId(request.getProductId());
        order.setQuantity(request.getQuantity());
        order.setUnitPrice(request.getUnitPrice());
        order.setStatus(OrderStatus.ORDER_CREATED);
        
        Order savedOrder = orderRepository.save(order);
        
        StateMachine<OrderState, OrderEvent> sm = build(orderId);
        sendEvent(orderId, sm, OrderEvent.CREATE_ORDER);

        return savedOrder;
    }

    public Optional<Order> getOrder(String orderId) {
        return orderRepository.findById(orderId);
    }

    private void sendEvent(String orderId, StateMachine<OrderState, OrderEvent> sm, OrderEvent event) {
        MessageBuilder<OrderEvent> msg = MessageBuilder.withPayload(event).setHeader("order_id", orderId);
        try {
            sm.sendEvent(msg.build());
            stateMachinePersister.persist(sm, orderId);
        } catch (Exception e) {
            log.error("Error sending event {} to state machine for order {}", event, orderId, e);
        }
    }

    private StateMachine<OrderState, OrderEvent> build(String orderId) {
        StateMachine<OrderState, OrderEvent> sm = stateMachineFactory.getStateMachine(orderId);
        sm.getStateMachineAccessor().doWithAllRegions(sma -> {
            sma.addStateMachineInterceptor(orderStateChangeInterceptor);
        });
        
        try {
            sm.start();
            return stateMachinePersister.restore(sm, orderId);
        } catch (Exception e) {
            log.error("Error restoring state machine for order {}", orderId, e);
            return sm;
        }
    }
}
