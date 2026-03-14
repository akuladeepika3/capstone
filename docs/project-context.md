# Project Context

This repository is being built as:

Scalify Commerce – A Distributed E-Commerce Platform with Event-Driven Architecture

## Required Architectural Scope

- UI Service
- User Service
- Product Service
- Inventory Service
- Order Service
- Payment Service
- Notification Service
- API Gateway
- Redis cache
- Kafka event streaming
- MySQL persistence
- Dockerized deployment
- AWS-ready infrastructure design

## Required Technical Stack

- Spring Boot 3
- Spring Security with JWT
- Spring Data JPA
- Spring Cloud Gateway
- Spring Kafka
- Thymeleaf-based UI microservice
- Redis with Spring Cache
- MySQL
- PostgreSQL portability target
- Docker
- AWS: EC2, RDS, ElastiCache

## Design Principles

- Event-Driven Architecture
- REST APIs for synchronous access
- Cache-first hot reads where appropriate
- Message broker decoupling
- Distributed transactions through eventual consistency
- Product search support
- DB portability through JPA/Hibernate and externalized datasource configuration

## Implementation Note

The current codebase implements this as an end-to-end baseline monorepo with:

- a shared common module
- Kafka event contracts
- JWT validation at the gateway
- a separate UI microservice
- a separate inventory microservice
- product catalogue search
- service-local persistence boundaries
- JPA/Hibernate-based persistence designed to reduce friction when moving from MySQL to PostgreSQL
