# Order Service

Owns the order aggregate and its state transitions.

## Responsibilities

- Create orders with `PENDING` status
- Publish `ORDER_CREATED` after persistence
- Consume payment outcome events
- Transition order states through eventual consistency

