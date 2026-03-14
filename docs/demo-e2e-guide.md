# E2E Demo Guide

This document explains how to run the complete Scalify Commerce demo and what response to expect at each step.

## Prerequisites

- Maven installed
- Docker Desktop running
- Docker Compose available

## Start the platform

From the repo root:

```bash
cd /Users/saisasikiranminnakuru/deepika/scalify-commerce
mvn clean package
docker compose up --build
```

Wait for the services to become available:

- API Gateway: `http://localhost:8080`
- UI Service through gateway: `http://localhost:8080/app`
- MailHog: `http://localhost:8025`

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

This step is mandatory. The demo script and manual API calls will only work after the services are started with Docker Compose.

If you want to run the stack in the background:

```bash
docker compose up --build -d
```

If you want a clean restart that resets the databases and containers:

```bash
docker compose down -v
docker compose up --build -d
```

## Run the automated demo script

```bash
chmod +x scripts/demo-e2e-flow.sh
./scripts/demo-e2e-flow.sh
```

## Optional browser demo

You can also use the separate UI microservice through the gateway:

```text
http://localhost:8080/app
```

What the UI supports:

- listing the product catalogue
- searching products by text and category
- adding products as seller/admin
- updating inventory through the inventory microservice
- placing orders as a customer

## Collect console logs into the repo

If you want to save all running service logs into a local `logs/` folder:

```bash
chmod +x scripts/collect-logs.sh
./scripts/collect-logs.sh
```

This creates timestamped files such as:

- `logs/compose-all-<timestamp>.log`
- `logs/payment-service-<timestamp>.log`
- `logs/order-service-<timestamp>.log`
- `logs/notification-service-<timestamp>.log`

Use those files when you want to inspect exceptions or share service output.

## Manual Step-by-Step Demo

### 1. Register admin user

Request:

```bash
curl -s -X POST http://localhost:8080/api/users/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email":"admin@scalify.com",
    "password":"Password@123",
    "fullName":"Admin User",
    "role":"ADMIN"
  }'
```

Expected response shape:

```json
{
  "userId": 1,
  "email": "admin@scalify.com",
  "fullName": "Admin User",
  "role": "ADMIN",
  "accessToken": "<jwt-token>"
}
```

### 2. Register customer user

Request:

```bash
curl -s -X POST http://localhost:8080/api/users/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email":"buyer@scalify.com",
    "password":"Password@123",
    "fullName":"Buyer User",
    "role":"CUSTOMER"
  }'
```

Expected response shape:

```json
{
  "userId": 2,
  "email": "buyer@scalify.com",
  "fullName": "Buyer User",
  "role": "CUSTOMER",
  "accessToken": "<jwt-token>"
}
```

### 3. Login as admin

Request:

```bash
curl -s -X POST http://localhost:8080/api/users/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email":"admin@scalify.com",
    "password":"Password@123"
  }'
```

Expected response shape:

```json
{
  "userId": 1,
  "email": "admin@scalify.com",
  "fullName": "Admin User",
  "role": "ADMIN",
  "accessToken": "<jwt-token>"
}
```

Use the returned token as `ADMIN_TOKEN`.

### 4. Create product

Request:

```bash
curl -s -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "sku":"SKU-1001",
    "name":"Mechanical Keyboard",
    "description":"Wireless keyboard",
    "price":5499.00,
    "availableQuantity":10,
    "category":"Accessories"
  }'
```

Expected response shape:

```json
{
  "id": 1,
  "sku": "SKU-1001",
  "name": "Mechanical Keyboard",
  "description": "Wireless keyboard",
  "price": 5499.00,
  "availableQuantity": 10,
  "category": "Accessories",
  "active": true
}
```

Use the returned `id` as `PRODUCT_ID`.

### 4A. Search the product catalogue

Request:

```bash
curl -s "http://localhost:8080/api/products?q=keyboard&category=Accessories"
```

Expected response shape:

```json
[
  {
    "id": 1,
    "sku": "SKU-1001",
    "name": "Mechanical Keyboard",
    "description": "Wireless keyboard",
    "price": 5499.00,
    "availableQuantity": 10,
    "category": "Accessories",
    "active": true
  }
]
```

### 4B. Add inventory through the inventory service

Request:

```bash
curl -s -X POST http://localhost:8080/api/inventory \
  -H "Authorization: Bearer ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "productId":1,
    "warehouseCode":"BLR-1",
    "totalQuantity":20,
    "reservedQuantity":2
  }'
```

Expected response shape:

```json
{
  "id": 1,
  "productId": 1,
  "warehouseCode": "BLR-1",
  "totalQuantity": 20,
  "reservedQuantity": 2,
  "availableQuantity": 18,
  "updatedAt": "<timestamp>"
}
```

### 5. Login as customer

Request:

```bash
curl -s -X POST http://localhost:8080/api/users/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email":"buyer@scalify.com",
    "password":"Password@123"
  }'
```

Expected response shape:

```json
{
  "userId": 2,
  "email": "buyer@scalify.com",
  "fullName": "Buyer User",
  "role": "CUSTOMER",
  "accessToken": "<jwt-token>"
}
```

Use the returned token as `CUSTOMER_TOKEN`.

### 6. Place order

Request:

```bash
curl -s -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer CUSTOMER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "currency":"INR",
    "shippingAddress":"Bengaluru, India",
    "items":[
      {
        "productId":1,
        "productName":"Mechanical Keyboard",
        "quantity":1,
        "unitPrice":5499.00
      }
    ]
  }'
```

Expected response shape:

```json
{
  "id": 1,
  "userId": 2,
  "status": "PAYMENT_PROCESSING",
  "totalAmount": 5499.00,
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

What happens internally:

- Order Service saves the order
- Order Service publishes `order.created`
- Payment Service consumes the event
- Payment Service saves a payment record
- Payment Service publishes `payment.processed`
- Order Service consumes `payment.processed`
- Notification Service consumes `payment.processed`

Use the returned `id` as `ORDER_ID`.

### 7. Check updated order status

Request:

```bash
curl -s http://localhost:8080/api/orders/ORDER_ID \
  -H "Authorization: Bearer CUSTOMER_TOKEN"
```

Expected response shape after event processing:

```json
{
  "id": 1,
  "userId": 2,
  "status": "CONFIRMED",
  "totalAmount": 5499.00,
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

If you check too fast, it may still briefly show `PAYMENT_PROCESSING`.

### 8. Check payment record

Request:

```bash
curl -s http://localhost:8080/api/payments/order/ORDER_ID \
  -H "Authorization: Bearer CUSTOMER_TOKEN"
```

Expected response shape:

```json
{
  "id": 1,
  "orderId": 1,
  "userId": 2,
  "amount": 5499.00,
  "currency": "INR",
  "status": "SUCCESS",
  "transactionId": "txn-<random>",
  "processedAt": "<timestamp>",
  "reason": "Payment authorized"
}
```

### 9. Check notification API

Request:

```bash
curl -s http://localhost:8080/api/notifications/me \
  -H "Authorization: Bearer CUSTOMER_TOKEN"
```

Expected response shape:

```json
[
  {
    "id": 1,
    "orderId": 1,
    "channel": "EMAIL",
    "subject": "Order confirmed",
    "message": "Your order 1 has been confirmed with transaction txn-<random>",
    "deliveryStatus": "SENT",
    "sentAt": "<timestamp>"
  }
]
```

### 10. Show email in MailHog

Open:

```text
http://localhost:8025
```

Expected result:

- one email for the customer
- subject `Order confirmed`
- body contains the order id and transaction id

## Domain and database notes

- In this repo, `domain` packages contain the core model/entity classes for each microservice.
- The persistence layer uses Spring Data JPA and Hibernate, which is the main db-agnostic layer here.
- To move from MySQL to PostgreSQL, the main changes are expected to be datasource configuration, infrastructure, and later schema migration scripts.

## Suggested live-demo narration

Use this sequence while presenting:

1. User authenticates and receives a JWT from User Service.
2. API Gateway validates the JWT and forwards user identity to internal services.
3. Customer places an order through the gateway.
4. Order Service persists the order with `PAYMENT_PROCESSING`.
5. Order Service publishes `order.created` to Kafka.
6. Payment Service consumes the event and creates a payment record.
7. Payment Service publishes `payment.processed`.
8. Order Service updates the order status to `CONFIRMED`.
9. Notification Service sends the confirmation email.
10. MailHog shows the delivered email.

## Troubleshooting

### Services are not running

The script does not start the application stack by itself. Start the servers first:

```bash
cd /Users/saisasikiranminnakuru/deepika/scalify-commerce
mvn clean package
docker compose up --build -d
```

Then run:

```bash
./scripts/demo-e2e-flow.sh
```

### User already exists

You may see:

```json
{
  "message": "User already exists for email buyer@scalify.com"
}
```

This means the previous run already created that user. Either:

- restart with clean databases
- or use different email addresses

### Order status not yet updated

If order status is still `PAYMENT_PROCESSING`, wait a few seconds and call the order API again.

### No email visible

Check:

- `docker compose ps`
- `docker compose logs -f notification-service`
- MailHog is open on `http://localhost:8025`
