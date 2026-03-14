# Scalify Commerce

Scalify Commerce is a distributed e-commerce backend built as a Spring Boot 3 microservices monorepo. The target is an architect-level backend that combines synchronous REST APIs with event-driven workflows, service-local persistence, Redis-backed caching, and an AWS-ready deployment model.

## Title

Scalify Commerce – A Distributed E-Commerce Platform with Event-Driven Architecture

## Tech Stack

- Spring Boot 3
- Spring Security with JWT
- Spring Data JPA
- Spring Cloud Gateway
- Spring Kafka
- Redis with Spring Cache
- MySQL
- Docker and Docker Compose
- AWS-ready deployment targets: EC2, RDS, ElastiCache, ALB, MSK/ECS evolution path

## Implemented Services

- `api-gateway`: central ingress, JWT validation, route forwarding, identity header propagation
- `ui-service`: separate web UI microservice for sellers and customers
- `user-service`: user registration, login, JWT issuance, profile lookup
- `product-service`: product catalog APIs, stock updates, Redis-cached reads
- `inventory-service`: inventory-by-product APIs with warehouse and reserved/available counts
- `order-service`: order capture, total calculation, event publication, payment-driven status reconciliation
- `payment-service`: asynchronous payment handling, payment record persistence, event emission
- `notification-service`: notification persistence and mock email dispatch on payment completion
- `cart-service`: lightweight placeholder service kept for the existing monorepo shape
- `platform-common`: shared JWT and Kafka event contracts

## Services And Ports

- `api-gateway` -> `8080`
- `user-service` -> `8081`
- `product-service` -> `8082`
- `cart-service` -> `8083`
- `order-service` -> `8084`
- `payment-service` -> `8085`
- `notification-service` -> `8086`
- `ui-service` -> `8087`
- `inventory-service` -> `8088`
- `mysql` -> `3306`
- `redis` -> `6379`
- `kafka` -> `9092`
- `zookeeper` -> `2181`
- `mailhog smtp` -> `1025`
- `mailhog ui` -> `8025`

## Event Flow

1. User authenticates through `user-service` and receives a JWT.
2. Client calls protected APIs through `api-gateway`.
3. Gateway validates the token and forwards identity via `X-User-*` headers.
4. `order-service` creates an order and publishes `order.created`.
5. `payment-service` consumes `order.created`, persists a payment, and publishes `payment.processed`.
6. `order-service` consumes `payment.processed` and marks the order `CONFIRMED` or `PAYMENT_FAILED`.
7. `notification-service` consumes `payment.processed`, stores a notification log, and sends a mock email via MailHog.

## Repository Layout

```text
scalify-commerce/
├── api-gateway/
├── ui-service/
├── platform-common/
├── user-service/
├── product-service/
├── inventory-service/
├── cart-service/
├── order-service/
├── payment-service/
├── notification-service/
├── docker/
├── docs/
├── docker-compose.yml
└── pom.xml
```

## Local Run

1. Build the jars:

```bash
mvn clean package
```

2. Start the full stack:

```bash
docker compose up --build
```

3. Access:

- UI Service through gateway: `http://localhost:8080/app`
- API Gateway: `http://localhost:8080`
- Inventory API: `http://localhost:8080/api/inventory`
- MailHog UI: `http://localhost:8025`
- MySQL: `localhost:3306`
- Kafka: `localhost:9092`
- Redis: `localhost:6379`

## Sample API Flow

Register:

```http
POST /api/users/auth/register
Content-Type: application/json

{
  "email": "buyer@scalify.com",
  "password": "Password@123",
  "fullName": "Scalify Buyer",
  "role": "CUSTOMER"
}
```

Create a product as admin:

```http
POST /api/products
Authorization: Bearer <admin-token>
Content-Type: application/json

{
  "sku": "SKU-1001",
  "name": "Mechanical Keyboard",
  "description": "Wireless mechanical keyboard",
  "price": 5499.00,
  "availableQuantity": 12,
  "category": "Accessories"
}
```

Search products:

```http
GET /api/products?q=keyboard&category=Accessories
```

Create or update inventory as admin:

```http
POST /api/inventory
Authorization: Bearer <admin-token>
Content-Type: application/json

{
  "productId": 1,
  "warehouseCode": "BLR-1",
  "totalQuantity": 20,
  "reservedQuantity": 2
}
```

Create an order:

```http
POST /api/orders
Authorization: Bearer <customer-token>
Content-Type: application/json

{
  "currency": "INR",
  "shippingAddress": "Bengaluru, India",
  "items": [
    {
      "productId": 1,
      "productName": "Mechanical Keyboard",
      "quantity": 1,
      "unitPrice": 5499.00
    }
  ]
}
```

## Architectural Notes

- Authentication is centralized at the gateway; downstream services consume trusted identity headers in containerized/internal deployments.
- Redis is used for hot-read caches in user, product, order, and payment services.
- Eventual consistency is used for order-to-payment-to-notification coordination.
- Each service is configured with its own MySQL schema, even when local development uses one MySQL server.
- JPA/Hibernate forms the db-agnostic persistence layer; MySQL and PostgreSQL drivers are both included so most DB migration work is reduced to JDBC URL, credentials, and vendor-specific migration scripts.
- `domain` packages hold the core model/entity layer for each service.

## Current Limitations

- Reliable event delivery is still direct Kafka publication; an outbox pattern is the next production-hardening step.
- Inventory reservation is not yet coordinated across product and order services.
- Automated execution could not be run in this environment because `mvn` and `docker` are not installed locally.
