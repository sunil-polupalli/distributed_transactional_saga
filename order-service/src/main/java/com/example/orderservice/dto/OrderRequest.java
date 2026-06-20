package com.example.orderservice.dto;

public class OrderRequest {
    private String id;
    private String orderId;
    private Long customerId;
    private Long productId;
    private Integer quantity;
    private Double unitPrice;

    public String getId() { return id != null ? id : orderId; }
    public void setId(String id) { this.id = id; }

    public String getOrderId() { return orderId != null ? orderId : id; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public Double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(Double unitPrice) { this.unitPrice = unitPrice; }
}
