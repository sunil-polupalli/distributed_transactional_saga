package com.example.orderservice.service;

import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import com.example.orderservice.statemachine.OrderEvent;
import com.example.orderservice.statemachine.OrderState;
import org.springframework.messaging.Message;
import org.springframework.statemachine.StateMachine;
import org.springframework.statemachine.state.State;
import org.springframework.statemachine.support.StateMachineInterceptorAdapter;
import org.springframework.statemachine.transition.Transition;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

@Component
public class OrderStateChangeInterceptor extends StateMachineInterceptorAdapter<OrderState, OrderEvent> {

    private static final Logger log = LoggerFactory.getLogger(OrderStateChangeInterceptor.class);

    private final OrderRepository orderRepository;

    public OrderStateChangeInterceptor(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public void preStateChange(State<OrderState, OrderEvent> state, Message<OrderEvent> message,
                               Transition<OrderState, OrderEvent> transition, StateMachine<OrderState, OrderEvent> stateMachine,
                               StateMachine<OrderState, OrderEvent> rootStateMachine) {
        
        String orderId = stateMachine.getId();
        Optional<Order> orderOptional = orderRepository.findById(orderId);
        
        if (orderOptional.isPresent()) {
            Order order = orderOptional.get();
            order.setStatus(OrderStatus.valueOf(state.getId().name()));
            orderRepository.save(order);
        }
        
        log.info("Saga for order {} transitioning from {} to {} on event {}",
                orderId,
                transition.getSource() != null ? transition.getSource().getId() : "none",
                transition.getTarget() != null ? transition.getTarget().getId() : "none",
                message != null ? message.getPayload() : "none");
    }
}
