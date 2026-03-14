# Payment Service

Owns payment execution and external gateway coordination.

## Responsibilities

- Consume `ORDER_CREATED`
- Process payment idempotently
- Publish `PAYMENT_SUCCESS` or failure events
- Record payment transactions in its own store

