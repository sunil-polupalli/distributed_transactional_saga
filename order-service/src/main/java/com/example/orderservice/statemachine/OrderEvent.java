package com.example.orderservice.statemachine;

public enum OrderEvent {
    CREATE_ORDER,
    PAYMENT_SUCCESS,
    PAYMENT_FAILED,
    INVENTORY_SUCCESS,
    INVENTORY_FAILED
}
