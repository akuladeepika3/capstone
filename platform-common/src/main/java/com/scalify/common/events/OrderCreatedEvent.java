package com.scalify.common.events;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderCreatedEvent(
        Long orderId,
        Long userId,
        BigDecimal amount,
        String currency,
        Instant createdAt
) {
}
