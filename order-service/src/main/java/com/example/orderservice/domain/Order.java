package com.example.orderservice.domain;

import javax.persistence.*;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    private String id;

    private Long customerId;
    private Long productId;
    private Integer quantity;
    private Double unitPrice;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    public Order() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(Double unitPrice) { this.unitPrice = unitPrice; }

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
}
