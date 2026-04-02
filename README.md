# Microservices Saga Pattern Demo

A production-inspired microservices architecture demonstrating the
Orchestration Saga Pattern, built with Spring Boot, Kafka, and Resilience4J.

## Architecture
```
API Gateway (8080)
    │
    ├── Order Service (8081)      ← Saga Orchestrator
    ├── Inventory Service (8082)
    ├── Payment Service (8083)
    └── Notification Service (8084)
```

## Key Concepts Demonstrated

### Saga Pattern (Orchestration)
Manages distributed transactions across multiple services.
If any step fails, compensating transactions automatically roll back
previous steps to maintain data consistency.

**Happy path:**
1. Create order (PENDING)
2. Reserve inventory (INVENTORY_RESERVED)
3. Charge payment (PAYMENT_PROCESSING)
4. Confirm order (CONFIRMED)

**Failure path (e.g. payment fails):**
- inventory.release() ← compensating transaction
- order.cancel() ← compensating transaction

### Feign Client
Declarative HTTP client for synchronous service-to-service communication.
No boilerplate RestTemplate code needed.

### Circuit Breaker (Resilience4J)
Prevents cascade failures. When a downstream service repeatedly fails,
the circuit opens and requests are redirected to a fallback method.

### Apache Kafka
Asynchronous event-driven communication. When an order is confirmed,
an `OrderCreatedEvent` is published to the `order-events` topic.
Notification Service consumes this event independently.

## Tech Stack

| Technology | Purpose |
|---|---|
| Spring Boot 3.2 | Microservice framework |
| Spring Cloud OpenFeign | Declarative HTTP client |
| Resilience4J | Circuit breaker |
| Apache Kafka | Async messaging |
| PostgreSQL | Per-service databases |
| Docker Compose | Infrastructure orchestration |

## Running the Project

### Prerequisites
- Java 17+
- Docker Desktop

### Start infrastructure
```bash
docker compose up -d
```

### Run services (in order)
1. InventoryServiceApplication
2. PaymentServiceApplication
3. NotificationServiceApplication
4. OrderServiceApplication

## API Usage

### Create order (success)
```bash
POST http://localhost:8081/api/orders
{
  "customerId": "customer-1",
  "items": [{"productId": "prod-1", "quantity": 2, "price": 50.0}]
}
```
Response: `200 OK` — status: `CONFIRMED`

### Create order (payment failure → triggers compensation)
```bash
POST http://localhost:8081/api/orders
{
  "customerId": "customer-fail",
  "items": [{"productId": "prod-1", "quantity": 2, "price": 50.0}]
}
```
Response: `400 Bad Request` — status: `FAILED`, inventory released

### Create order (out of stock)
```bash
POST http://localhost:8081/api/orders
{
  "customerId": "customer-1",
  "items": [{"productId": "prod-out", "quantity": 1, "price": 10.0}]
}
```
Response: `400 Bad Request` — status: `FAILED`, insufficient stock