# User Service

Owns user accounts, addresses, and profile management.

## Responsibilities

- Persist user domain data in its own MySQL schema
- Expose REST APIs for user operations
- Cache hot reads in Redis
- Publish and consume user-related Kafka events as needed

