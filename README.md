# 📦 Distributed Transactional Saga with Spring State Machine

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://java.oracle.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring State Machine](https://img.shields.io/badge/Spring%20State%20Machine-3.2.1-blue.svg)](https://spring.io/projects/spring-statemachine)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14-blue.svg)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-Enabled-blue.svg)](https://www.docker.com/)

A robust, fault-tolerant microservices architecture demonstrating the **Saga Pattern** orchestrated by **Spring State Machine**. This project mimics a real-world e-commerce backend processing environment where distributed transactions and eventual consistency are critical.

---

## 📖 Table of Contents

- [Architecture Overview](#-architecture-overview)
- [Microservices Landscape](#-microservices-landscape)
- [State Machine Workflow](#-state-machine-workflow)
- [Technologies Used](#-technologies-used)
- [Getting Started](#-getting-started)
- [API Documentation](#-api-documentation)
- [Testing Scenarios](#-testing-scenarios)

---

## 🏗 Architecture Overview

In a distributed microservices environment, maintaining data consistency across service boundaries is a significant challenge. Traditional two-phase commit (2PC) protocols are often unsuitable due to their synchronous, blocking nature. 

This project solves this using the **Saga Pattern**: managing a long-running transaction as a sequence of smaller, local transactions. The **Order Service** acts as the central Orchestrator, utilizing Spring State Machine to track the saga's lifecycle, emit events, coordinate downstream services, and execute compensating transactions if failures occur.

```mermaid
graph LR
    User([Client]) -->|1. POST /api/orders| Order(Order Service <br/> *Orchestrator*)
    Order -->|2. Process Payment| Payment(Payment Service)
    Payment -.->|3. Payment Result| Order
    Order -->|4. Reserve Inventory| Inventory(Inventory Service)
    Inventory -.->|5. Inventory Result| Order
    
    Order -.->|Compensation: Cancel Payment| Payment
    
    classDef service fill:#f9f,stroke:#333,stroke-width:2px;
    class Order,Payment,Inventory service;
```

---

## 🧩 Microservices Landscape

The system consists of three independent Spring Boot applications:

1. **Order Service (`:8080`)**: The core orchestrator. Manages the Spring State Machine, persists saga contexts to PostgreSQL, and exposes endpoints to create and track orders.
2. **Payment Service (`:8081`)**: Simulates payment processing. Exposes endpoints to process and compensate (cancel) payments.
3. **Inventory Service (`:8082`)**: Simulates inventory reservations. Deterministically fails on specific requests to test the robustness of the saga's compensation flows.

---

## ⚙️ State Machine Workflow

The Order Service manages the saga through the following states and events:

### States
`ORDER_CREATED` ➔ `PAYMENT_PENDING` ➔ `PAYMENT_COMPLETED` ➔ `INVENTORY_RESERVED` ➔ `ORDER_COMPLETED`
**(Failure State):** `ORDER_FAILED`

### Flow
1. **`CREATE_ORDER`**: Transitions to `PAYMENT_PENDING` and triggers a call to the Payment Service.
2. **`PAYMENT_SUCCESS`**: Transitions to `PAYMENT_COMPLETED` and triggers a call to the Inventory Service.
3. **`INVENTORY_SUCCESS`**: Transitions to `INVENTORY_RESERVED` and automatically completes the order (`ORDER_COMPLETED`).
4. **Compensation**: If `PAYMENT_FAILED` occurs, the order goes to `ORDER_FAILED`. If `INVENTORY_FAILED` occurs, the order transitions to `ORDER_FAILED` and a **compensating transaction** is sent to the Payment Service to refund the customer.

---

## 💻 Technologies Used

- **Java 17** & **Spring Boot 3.2.x**
- **Spring State Machine 3.2.1** for declarative state orchestration.
- **Spring Data JPA** for robust state persistence and entity management.
- **PostgreSQL 14** as the primary relational database.
- **Docker & Docker Compose** for seamless containerization and environment management.

---

## 🚀 Getting Started

### Prerequisites
- [Docker](https://docs.docker.com/get-docker/)
- [Docker Compose](https://docs.docker.com/compose/install/)

### Installation & Execution

1. **Clone the repository** (if applicable) and navigate to the root directory.
2. **Configure Environment Variables**:
   ```bash
   cp .env.example .env
   ```
3. **Build and Spin Up Containers**:
   ```bash
   docker-compose up --build -d
   ```
4. **Verify Health**:
   Wait a few moments for the database to initialize. Run `docker-compose ps` to ensure all 4 containers (`saga-db`, `order-service`, `payment-service`, `inventory-service`) are `Up` and `Healthy`.

---

## 📡 API Documentation

### 1. Create an Order (Start Saga)
**Endpoint:** `POST http://localhost:8080/api/orders`

**Payload:**
```json
{
  "customerId": 1,
  "productId": 1,
  "quantity": 2,
  "unitPrice": 50.00
}
```

**Response (202 Accepted):**
```json
{
  "orderId": "100",
  "status": "ORDER_COMPLETED",
  "message": "Order creation process initiated.",
  "amount": null
}
```

### 2. Check Order Status
**Endpoint:** `GET http://localhost:8080/api/orders/{orderId}`

**Response (200 OK):**
```json
{
  "orderId": "100",
  "status": "ORDER_COMPLETED",
  "message": null,
  "amount": 100.00
}
```

---

## 🧪 Testing Scenarios

We have configured the mock downstream services to deterministically fail based on the `orderId` provided in the request payload. You can provide an explicit `orderId` in the `POST` request to trigger these scenarios. Refer to the `submission.json` file for the trigger IDs.

### Scenario A: Happy Path
- **Action**: Submit an order with `"orderId": "100"`
- **Result**: The order successfully transitions through payment and inventory. Final status: `ORDER_COMPLETED`.

### Scenario B: Payment Failure
- **Action**: Submit an order with `"orderId": "201"`
- **Result**: The payment service simulates a failure. The saga halts, inventory is never called, and the final status is `ORDER_FAILED`.

### Scenario C: Inventory Failure (Compensation Test)
- **Action**: Submit an order with `"orderId": "302"`
- **Result**: Payment succeeds, but inventory fails. The state machine catches this failure and automatically fires a **compensation request** (`POST /api/payments/cancel`) to refund the customer. Final status: `ORDER_FAILED`.

### Scenario D: System Fault Tolerance
- **Action**: Inject a sleep/delay in the payment service, submit an order, and immediately restart the `order-service` Docker container (`docker-compose restart order-service`).
- **Result**: Because the Spring State Machine context is backed by PostgreSQL, the orchestrator will instantly recover the inflight saga upon startup and successfully complete the transaction.
