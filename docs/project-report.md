# Applied Software Project Report

## Project Title

Scalify Commerce – A Distributed E-Commerce Platform with Event-Driven Architecture

## Abstract

Scalify Commerce is a distributed e-commerce backend platform designed to demonstrate how a modern online commerce system can be decomposed into independently deployable services while still supporting coherent business workflows. The project uses Spring Boot 3 and an event-driven architecture to separate concerns across user management, product catalog management, inventory ownership, order orchestration, payment processing, notification delivery, a dedicated user interface service, and centralized traffic control through an API Gateway. The platform combines REST APIs for direct client interaction with Kafka-based asynchronous messaging for cross-service workflows. Redis is used for caching, MySQL is used for persistence in the default setup, PostgreSQL portability is supported through JPA/Hibernate and externalized datasource configuration, Docker Compose is used for local deployment, and the infrastructure model is designed for later deployment on AWS using EC2, RDS, ElastiCache, and optionally MSK or ECS. The resulting system demonstrates eventual consistency, message-driven decoupling, search-enabled catalogue access, and database-per-service boundaries in a realistic commerce domain.

## Chapter 1: Introduction

### 1.1 Background

Traditional monolithic commerce systems become difficult to scale, deploy, and evolve as product features and engineering teams grow. Critical workflows such as authentication, catalog browsing, ordering, payment, and notification often operate with very different performance and reliability characteristics. A microservices-based approach allows each bounded context to evolve independently while preserving domain boundaries and improving operational scalability.

### 1.2 Problem Statement

The objective of this project is to design and implement an e-commerce backend that is not limited to a simple shopping cart demonstration. Instead, it targets an architect-level design in which services are decoupled, independently deployable, event-aware, and suitable for extension into a cloud-native production architecture.

### 1.3 Objectives

- Design a distributed e-commerce backend using Spring Boot 3 microservices.
- Implement secure authentication using JWT.
- Use Kafka for asynchronous communication between order, payment, and notification workflows.
- Use Redis to improve read performance for selected service APIs.
- Use MySQL with database ownership kept per service.
- Support a separate UI microservice for customer and seller workflows.
- Separate inventory concerns from the product catalogue.
- Support product search.
- Keep the persistence layer extensible enough to move to PostgreSQL with minimal code changes.
- Provide Dockerized local deployment.
- Produce an AWS-ready infrastructure design.

### 1.4 Scope

The implemented scope includes:

- API Gateway
- UI Service
- User Service
- Product Service
- Inventory Service
- Order Service
- Payment Service
- Notification Service
- Supporting cart placeholder service retained from the existing monorepo structure
- Redis, Kafka, MySQL, Docker Compose, and AWS deployment guidance

## Chapter 2: Technology Stack

### 2.1 Backend Technologies

- Spring Boot 3 for service development
- Spring Security for authentication support
- Spring Data JPA for relational persistence
- Spring Cloud Gateway for central routing
- Spring Kafka for event publication and consumption
- Thymeleaf for the dedicated UI service
- Spring Cache with Redis for read optimization
- MySQL as the relational database
- PostgreSQL as the intended secondary relational target with minimal application-layer change

### 2.2 DevOps and Infrastructure

- Docker and Docker Compose for local orchestration
- MailHog for local notification testing
- AWS-ready deployment design covering EC2, RDS, ElastiCache, ALB, and future MSK/ECS adoption

## Chapter 3: System Architecture

### 3.1 High-Level Architecture

The architecture is centered around an API Gateway that receives all client traffic. Authentication is performed through the User Service, which issues JWTs. The gateway validates those tokens and forwards trusted identity headers to internal services. A separate UI Service provides browser-facing seller and customer pages while still using the gateway as the single backend entry point. Product data is queried synchronously through REST APIs, while inventory is owned by a dedicated Inventory Service. Product search is supported directly by the catalogue service. Order placement is a REST command, but downstream order confirmation is event-driven. Once an order is created, Order Service publishes an `order.created` event. Payment Service consumes it, records the payment result, and publishes `payment.processed`. Notification Service consumes the payment event and emits a user-facing confirmation or failure message. Order Service also consumes the payment result to finalize the order state.

### 3.2 Microservices

#### API Gateway

- Validates JWTs.
- Routes requests to downstream services.
- Propagates user identity through internal headers.

#### UI Service

- Provides a separate browser-facing customer and seller console.
- Lists the product catalogue.
- Supports customer order placement through gateway APIs.
- Supports seller-side product and inventory management through gateway APIs.

#### User Service

- Registers users.
- Verifies credentials.
- Generates JWT access tokens.
- Exposes current user/profile retrieval.

#### Product Service

- Manages product catalog records.
- Supports product creation and search.
- Uses Redis caching for catalog reads.

#### Inventory Service

- Maintains inventory records per product.
- Tracks total, reserved, and available quantity.
- Supports low-stock and per-product inventory views.

#### Order Service

- Accepts order requests.
- Calculates order totals.
- Stores line items and lifecycle state.
- Publishes and consumes Kafka events for payment coordination.

#### Payment Service

- Consumes order events.
- Persists payment records.
- Emits processed-payment events.

#### Notification Service

- Consumes payment result events.
- Persists notification history.
- Sends email to a local SMTP sink in development.

### 3.3 Architectural Patterns

- Event-Driven Architecture
- REST for synchronous interactions
- Database-per-service ownership
- Cache-aside read optimization
- Eventual consistency for distributed transactions

## Chapter 4: Database and Messaging Design

### 4.1 Persistence

Each service is configured with its own MySQL schema:

- `user_service`
- `product_service`
- `inventory_service`
- `cart_service`
- `order_service`
- `payment_service`
- `notification_service`

This preserves ownership boundaries even in local development, where a single MySQL server hosts multiple schemas.

### 4.2 Messaging Topics

- `order.created`
- `payment.processed`

### 4.3 Distributed Transaction Strategy

The platform avoids tightly coupled cross-service transactions. Instead, Order Service persists the order and emits an event. Payment and notification are completed asynchronously. Order status is reconciled after payment processing. This is eventual consistency, which is appropriate for microservices where service autonomy is preferred over distributed locking or two-phase commit.

## Chapter 5: Implementation Details

### 5.1 Security

JWT generation is implemented in the User Service. JWT verification is centralized at the API Gateway, which reduces duplicate token validation code across services. After validation, the gateway forwards `X-User-Id`, `X-User-Email`, and `X-User-Role` headers to downstream services in the trusted internal network.

### 5.2 Caching

Redis-backed caching is enabled for user, product, order, payment, and inventory-adjacent read patterns where repeated access is likely to occur. This demonstrates how cache-first access can be layered over service-local persistence without abandoning the primary database as the source of truth.

### 5.3 UI and Search

The platform now includes a dedicated UI microservice that runs separately from the API gateway and backend services. It offers seller and customer screens for listing products, placing orders, adding products, and managing inventory through gateway APIs. Product search is implemented in Product Service and supports free-text and category filtering.

### 5.4 Event Flow

1. The user authenticates and obtains a JWT.
2. The user creates an order through the API Gateway.
3. Order Service persists the order and publishes `order.created`.
4. Payment Service consumes the event and creates a payment record.
5. Payment Service publishes `payment.processed`.
6. Order Service updates the final order status.
7. Notification Service stores and dispatches a notification.

### 5.5 Dockerized Deployment

The repository includes:

- service Dockerfiles
- a top-level `docker-compose.yml`
- MySQL schema initialization scripts
- MailHog for observing notification traffic
- a dedicated UI service container

## Chapter 6: Testing Strategy

### 6.1 Implemented Test Coverage

The repo includes unit-oriented tests for:

- JWT issuance behavior in User Service
- catalog retrieval in Product Service
- UI controller rendering
- inventory quantity recalculation
- order total calculation in Order Service
- payment outcome processing in Payment Service
- notification persistence trigger behavior in Notification Service
- public/protected route identification in API Gateway
- baseline cart response behavior in Cart Service

### 6.2 Test Execution Status

The current workspace environment did not include `mvn` or `docker` at the time of implementation. As a result, automated test execution and full end-to-end runtime verification could not be executed within this session. The code and test suite were prepared for Maven-based execution once the required tooling is available.

## Chapter 7: AWS Deployment Design

### 7.1 Proposed Deployment

- Application Load Balancer in front of API Gateway
- EC2 or ECS for containerized service deployment
- Amazon RDS for service-owned relational persistence
- ElastiCache for Redis
- Amazon MSK as the managed Kafka target when needed

### 7.2 Operational Additions for Production

- Secrets Manager or Parameter Store for secret rotation
- CloudWatch for logs and metrics
- OpenTelemetry tracing
- CI/CD pipeline for image build and deployment
- WAF and rate-limiting in front of the gateway

## Chapter 8: Results and Observations

The implemented system demonstrates a practical microservices baseline rather than a monolithic CRUD application split into folders. The most important outcome is the combination of synchronous API behavior and asynchronous workflow completion. This gives the platform realistic service boundaries and better models the architecture used in larger commerce systems.

The current implementation is intentionally conservative. It proves the shape of the architecture, the event contracts, the gateway-based security model, the service ownership model, the separate UI layer, the distinct inventory boundary, and a search-enabled product catalogue. It is suitable as a strong foundation for production hardening.

## Chapter 9: Limitations and Future Enhancements

### 9.1 Current Limitations

- No transactional outbox yet
- No service discovery layer
- No schema migration tool yet
- Inventory reservation is not implemented
- UI authentication state is still token-paste based for demo simplicity
- End-to-end automated execution was blocked by missing local Maven and Docker tooling in this environment

### 9.2 Future Work

- Introduce Flyway or Liquibase
- Add Testcontainers integration tests
- Implement inventory reservation and compensation
- Replace token-paste UI flow with a proper browser login/session experience
- Add observability with tracing and metrics
- Move toward ECS/EKS and managed Kafka for production deployments

## Conclusion

Scalify Commerce demonstrates how to build a distributed e-commerce backend using Spring Boot microservices, JWT-based security, Kafka-driven domain workflows, Redis caching, MySQL-backed service persistence, PostgreSQL portability through JPA/Hibernate, a separate UI microservice, a dedicated inventory service, and Dockerized deployment. The design follows modern backend architecture principles and is suitable both as a portfolio-grade system design project and as a baseline for deeper production-grade enhancements.
