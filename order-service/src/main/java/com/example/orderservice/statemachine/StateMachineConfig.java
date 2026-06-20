package com.example.orderservice.statemachine;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.statemachine.config.EnableStateMachineFactory;
import org.springframework.statemachine.config.EnumStateMachineConfigurerAdapter;
import org.springframework.statemachine.config.builders.StateMachineConfigurationConfigurer;
import org.springframework.statemachine.config.builders.StateMachineStateConfigurer;
import org.springframework.statemachine.config.builders.StateMachineTransitionConfigurer;
import org.springframework.statemachine.data.jpa.JpaPersistingStateMachineInterceptor;
import org.springframework.statemachine.data.jpa.JpaStateMachineRepository;
import org.springframework.statemachine.data.jpa.JpaStateMachineRepository;
import org.springframework.statemachine.persist.DefaultStateMachinePersister;
import org.springframework.statemachine.persist.StateMachinePersister;
import org.springframework.statemachine.persist.StateMachineRuntimePersister;

import java.util.EnumSet;

@Configuration
@EnableStateMachineFactory
public class StateMachineConfig extends EnumStateMachineConfigurerAdapter<OrderState, OrderEvent> {

    private final SagaActions sagaActions;
    private final JpaStateMachineRepository jpaStateMachineRepository;

    public StateMachineConfig(SagaActions sagaActions, JpaStateMachineRepository jpaStateMachineRepository) {
        this.sagaActions = sagaActions;
        this.jpaStateMachineRepository = jpaStateMachineRepository;
    }

    @Bean
    public StateMachineRuntimePersister<OrderState, OrderEvent, String> stateMachineRuntimePersister() {
        return new JpaPersistingStateMachineInterceptor<>(jpaStateMachineRepository);
    }

    @Bean
    public StateMachinePersister<OrderState, OrderEvent, String> stateMachinePersister() {
        return new DefaultStateMachinePersister<>(stateMachineRuntimePersister());
    }

    @Override
    public void configure(StateMachineConfigurationConfigurer<OrderState, OrderEvent> config) throws Exception {
        config
            .withConfiguration()
            .autoStartup(false)
            .and()
            .withPersistence()
            .runtimePersister(stateMachineRuntimePersister());
    }

    @Override
    public void configure(StateMachineStateConfigurer<OrderState, OrderEvent> states) throws Exception {
        states
            .withStates()
            .initial(OrderState.ORDER_CREATED)
            .state(OrderState.PAYMENT_PENDING, sagaActions.paymentAction(), null)
            .state(OrderState.PAYMENT_COMPLETED, sagaActions.inventoryAction(), null)
            .state(OrderState.INVENTORY_RESERVED)
            .end(OrderState.ORDER_COMPLETED)
            .end(OrderState.ORDER_FAILED);
    }

    @Override
    public void configure(StateMachineTransitionConfigurer<OrderState, OrderEvent> transitions) throws Exception {
        transitions
            .withExternal()
                .source(OrderState.ORDER_CREATED).target(OrderState.PAYMENT_PENDING).event(OrderEvent.CREATE_ORDER)
                .and()
            .withExternal()
                .source(OrderState.PAYMENT_PENDING).target(OrderState.PAYMENT_COMPLETED).event(OrderEvent.PAYMENT_SUCCESS)
                .and()
            .withExternal()
                .source(OrderState.PAYMENT_PENDING).target(OrderState.ORDER_FAILED).event(OrderEvent.PAYMENT_FAILED)
                .and()
            .withExternal()
                .source(OrderState.PAYMENT_COMPLETED).target(OrderState.INVENTORY_RESERVED).event(OrderEvent.INVENTORY_SUCCESS)
                .and()
            .withExternal()
                .source(OrderState.PAYMENT_COMPLETED).target(OrderState.ORDER_FAILED).event(OrderEvent.INVENTORY_FAILED)
                .action(sagaActions.paymentCompensationAction())
                .and()
            // Automatically transition from INVENTORY_RESERVED to ORDER_COMPLETED
            .withExternal()
                .source(OrderState.INVENTORY_RESERVED).target(OrderState.ORDER_COMPLETED);
    }
}
