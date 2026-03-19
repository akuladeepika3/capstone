# Scalify Commerce System Diagrams

This document contains Mermaid diagrams for the major architectural and design views of the project.

## 1. End-to-End Sequence Diagram

```mermaid
sequenceDiagram
    actor Seller
    actor Customer
    participant UI as UI Service
    participant GW as API Gateway
    participant User as User Service
    participant Product as Product Service
    participant Inventory as Inventory Service
    participant Order as Order Service
    participant Kafka as Kafka
    participant Payment as Payment Service
    participant Notify as Notification Service
    participant Mail as MailHog

    Seller->>UI: Open seller console
    UI->>GW: Login request
    GW->>User: POST /api/users/auth/login
    User-->>GW: JWT token
    GW-->>UI: JWT token

    Seller->>UI: Add product
    UI->>GW: POST /api/products
    GW->>Product: Forward admin request
    Product-->>GW: Product created
    GW-->>UI: Product response

    Seller->>UI: Add inventory
    UI->>GW: POST /api/inventory
    GW->>Inventory: Forward admin request
    Inventory-->>GW: Inventory updated
    GW-->>UI: Inventory response

    Customer->>UI: Open customer console
    UI->>GW: Login request
    GW->>User: POST /api/users/auth/login
    User-->>GW: JWT token
    GW-->>UI: JWT token

    Customer->>UI: Browse/search products
    UI->>GW: GET /api/products?q=...
    GW->>Product: Search/list products
    Product-->>GW: Product catalogue
    GW-->>UI: Product catalogue

    Customer->>UI: Place order
    UI->>GW: POST /api/orders
    GW->>Order: Forward authenticated order
    Order->>Order: Save CustomerOrder + OrderLineItems
    Order->>Kafka: Publish order.created
    Order-->>GW: PAYMENT_PROCESSING order
    GW-->>UI: Initial order response

    Kafka-->>Payment: Consume order.created
    Payment->>Payment: Save PaymentRecord
    Payment->>Kafka: Publish payment.processed

    Kafka-->>Order: Consume payment.processed
    Order->>Order: Update order status

    Kafka-->>Notify: Consume payment.processed
    Notify->>Notify: Save NotificationLog
    Notify->>Mail: Send email

    Customer->>UI: View notifications
    UI->>GW: GET /api/notifications/me
    GW->>Notify: Forward customer request
    Notify-->>GW: Notification history
    GW-->>UI: Notification history
```

## 2. Class Diagrams

### 2.1 User, Product, and Inventory

```mermaid
classDiagram
    class UserAccount {
        Long id
        String email
        String passwordHash
        String fullName
        String role
        Instant createdAt
    }

    class Product {
        Long id
        String sku
        String name
        String description
        BigDecimal price
        Integer availableQuantity
        String category
        boolean active
        Instant updatedAt
        updateStock(Integer)
    }

    class InventoryItem {
        Long id
        Long productId
        String warehouseCode
        Integer totalQuantity
        Integer reservedQuantity
        Integer availableQuantity
        Instant updatedAt
        adjustInventory(Integer,Integer)
    }
```

### 2.2 Order, Payment, and Notification

```mermaid
classDiagram
    class CustomerOrder {
        Long id
        Long userId
        BigDecimal totalAmount
        String currency
        String shippingAddress
        OrderStatus status
        Instant createdAt
        addLineItem(OrderLineItem)
        markStatus(OrderStatus)
    }

    class OrderLineItem {
        Long id
        Long productId
        String productName
        Integer quantity
        BigDecimal unitPrice
    }

    class PaymentRecord {
        Long id
        Long orderId
        Long userId
        BigDecimal amount
        String currency
        PaymentStatus status
        String transactionId
        Instant processedAt
        String reason
    }

    class NotificationLog {
        Long id
        Long orderId
        Long userId
        String channel
        String subject
        String message
        String deliveryStatus
        Instant sentAt
    }

    CustomerOrder "1" *-- "many" OrderLineItem
```

### 2.3 Shared Events and Security Model

```mermaid
classDiagram
    class JwtPrincipal {
        Long userId
        String subject
        String role
        Instant issuedAt
        Instant expiresAt
    }

    class OrderCreatedEvent {
        Long orderId
        Long userId
        BigDecimal amount
        String currency
        Instant createdAt
    }

    class PaymentProcessedEvent {
        Long orderId
        Long paymentId
        Long userId
        PaymentStatus status
        String transactionId
        Instant processedAt
        String reason
    }
```

## 3. Entity Relationship Diagram

```mermaid
erDiagram
    USER_ACCOUNT {
        BIGINT id PK
        STRING email
        STRING password_hash
        STRING full_name
        STRING role
        TIMESTAMP created_at
    }

    PRODUCT {
        BIGINT id PK
        STRING sku
        STRING name
        STRING description
        DECIMAL price
        INT available_quantity
        STRING category
        BOOLEAN active
        TIMESTAMP updated_at
    }

    INVENTORY_ITEM {
        BIGINT id PK
        BIGINT product_id
        STRING warehouse_code
        INT total_quantity
        INT reserved_quantity
        INT available_quantity
        TIMESTAMP updated_at
    }

    CUSTOMER_ORDER {
        BIGINT id PK
        BIGINT user_id
        DECIMAL total_amount
        STRING currency
        STRING shipping_address
        STRING status
        TIMESTAMP created_at
    }

    ORDER_LINE_ITEM {
        BIGINT id PK
        BIGINT order_id FK
        BIGINT product_id
        STRING product_name
        INT quantity
        DECIMAL unit_price
    }

    PAYMENT_RECORD {
        BIGINT id PK
        BIGINT order_id
        BIGINT user_id
        DECIMAL amount
        STRING currency
        STRING status
        STRING transaction_id
        TIMESTAMP processed_at
        STRING reason
    }

    NOTIFICATION_LOG {
        BIGINT id PK
        BIGINT order_id
        BIGINT user_id
        STRING channel
        STRING subject
        STRING message
        STRING delivery_status
        TIMESTAMP sent_at
    }

    USER_ACCOUNT ||--o{ CUSTOMER_ORDER : places
    CUSTOMER_ORDER ||--|{ ORDER_LINE_ITEM : contains
    CUSTOMER_ORDER ||--o| PAYMENT_RECORD : results_in
    CUSTOMER_ORDER ||--o{ NOTIFICATION_LOG : generates
    PRODUCT ||--o| INVENTORY_ITEM : tracked_by
```

## 4. Use Case Diagrams By Service

### 4.1 UI Service

```mermaid
flowchart LR
    Seller((Seller/Admin))
    Customer((Customer))
    UI[UI Service]

    Seller -->|Manage products| UI
    Seller -->|Manage inventory| UI
    Customer -->|Browse catalogue| UI
    Customer -->|Search products| UI
    Customer -->|Place orders| UI
    Customer -->|View notifications| UI
```

### 4.2 API Gateway

```mermaid
flowchart LR
    Client((Client/UI))
    GW[API Gateway]
    Auth[Validate JWT]
    Route[Route To Services]
    Headers[Inject X-User Headers]

    Client --> GW
    GW --> Auth
    Auth --> Headers
    Headers --> Route
```

### 4.3 User Service

```mermaid
flowchart LR
    User((User))
    US[User Service]

    User -->|Register account| US
    User -->|Login| US
    User -->|Get current profile| US
    User -->|Get user by id| US
```

### 4.4 Product Service

```mermaid
flowchart LR
    Seller((Seller/Admin))
    Customer((Customer))
    PS[Product Service]

    Seller -->|Create product| PS
    Seller -->|Update stock field| PS
    Customer -->|List products| PS
    Customer -->|Search by text/category| PS
    Customer -->|Get product details| PS
```

### 4.5 Inventory Service

```mermaid
flowchart LR
    Seller((Seller/Admin))
    Ops((Operations/Monitoring))
    IS[Inventory Service]

    Seller -->|Create or update inventory| IS
    Ops -->|View inventory by product| IS
    Ops -->|View low-stock inventory| IS
```

### 4.6 Order Service

```mermaid
flowchart LR
    Customer((Customer))
    Payment((Payment Service))
    OS[Order Service]

    Customer -->|Create order| OS
    Customer -->|Get order details| OS
    Payment -->|Send payment status event| OS
```

### 4.7 Payment Service

```mermaid
flowchart LR
    Kafka((Kafka))
    Customer((Customer))
    PS[Payment Service]

    Kafka -->|Consume order.created| PS
    PS -->|Publish payment.processed| Kafka
    Customer -->|Get payment by order| PS
```

### 4.8 Notification Service

```mermaid
flowchart LR
    Kafka((Kafka))
    Customer((Customer))
    Mail((MailHog))
    NS[Notification Service]

    Kafka -->|Consume payment.processed| NS
    NS -->|Send email| Mail
    Customer -->|Get my notifications| NS
```

### 4.9 Cart Service

```mermaid
flowchart LR
    Customer((Customer))
    CS[Cart Service]

    Customer -->|View current cart placeholder| CS
```

## 5. Service-to-Service Interaction Summary

```mermaid
flowchart LR
    UI[UI Service] --> GW[API Gateway]
    GW --> User[User Service]
    GW --> Product[Product Service]
    GW --> Inventory[Inventory Service]
    GW --> Order[Order Service]
    GW --> Payment[Payment Service]
    GW --> Notify[Notification Service]
    GW --> Cart[Cart Service]

    Order --> Kafka[(Kafka)]
    Kafka --> Payment
    Payment --> Kafka
    Kafka --> Order
    Kafka --> Notify

    Notify --> Mail[MailHog]
    Product --> Redis[(Redis)]
    Inventory --> Redis
    User --> Redis
    Order --> Redis
    Payment --> Redis
```

