# Architecture Notes

## System Style

Scalify Commerce follows a hybrid microservice architecture:

- REST APIs handle client-facing commands and queries.
- Kafka carries asynchronous business events.
- Redis is used as a cache for hot reads.
- MySQL remains the system of record, with schema ownership kept per service.
- Distributed workflows use eventual consistency rather than 2PC.

## Services

- `api-gateway`
  - Validates JWTs.
  - Routes requests to downstream services.
  - Injects trusted identity headers for internal service calls.
- `ui-service`
  - Separate frontend microservice.
  - Provides seller and customer pages.
  - Uses gateway APIs instead of direct service-to-browser coupling.
- `user-service`
  - Registers users.
  - Authenticates credentials.
  - Issues JWTs.
- `product-service`
  - Stores product metadata and stock.
  - Exposes catalog queries.
  - Supports text/category search across the catalogue.
  - Caches product reads.
- `inventory-service`
  - Stores inventory by product and warehouse.
  - Tracks total, reserved, and available quantity.
  - Supports low-stock queries.
- `order-service`
  - Accepts checkout requests.
  - Stores order line items and status.
  - Publishes `order.created`.
  - Consumes `payment.processed`.
- `payment-service`
  - Consumes `order.created`.
  - Persists payment outcome.
  - Publishes `payment.processed`.
- `notification-service`
  - Consumes `payment.processed`.
  - Persists notification logs.
  - Sends email through a local SMTP sink.

## Service Ports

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

## Kafka Topics

- `order.created`
- `payment.processed`

## Request and Event Flow

1. `POST /api/users/auth/login` returns a JWT from `user-service`.
2. Protected requests go through `api-gateway`.
3. Gateway validates the token and forwards `X-User-Id`, `X-User-Email`, and `X-User-Role`.
4. `order-service` creates the order and publishes `order.created`.
5. `payment-service` consumes `order.created`, creates a payment record, and emits `payment.processed`.
6. `order-service` updates the order status based on `payment.processed`.
7. `notification-service` persists and dispatches a confirmation or failure notification.

## Data Ownership

- `user-service` -> `user_service`
- `product-service` -> `product_service`
- `inventory-service` -> `inventory_service`
- `cart-service` -> `cart_service`
- `order-service` -> `order_service`
- `payment-service` -> `payment_service`
- `notification-service` -> `notification_service`

## AWS Deployment Direction

- Place `api-gateway` behind an Application Load Balancer.
- Run containers on EC2 initially or ECS for managed orchestration.
- Move per-service schemas to Amazon RDS.
- Move Redis to ElastiCache.
- Move Kafka to Amazon MSK when operational maturity requires managed streaming.
- Add CloudWatch, X-Ray/OpenTelemetry, Secrets Manager, and WAF in a production rollout.

## Production Hardening Backlog

- Transactional outbox for guaranteed event publication.
- Flyway or Liquibase for repeatable schema migrations.
- Service discovery/config externalization.
- Structured tracing and centralized log correlation.
- Inventory reservation and compensation workflows.
