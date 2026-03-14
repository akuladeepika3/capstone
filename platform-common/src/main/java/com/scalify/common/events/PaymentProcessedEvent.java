package com.scalify.common.events;

import java.time.Instant;

public record PaymentProcessedEvent(
        Long orderId,
        Long paymentId,
        Long userId,
        PaymentStatus status,
        String transactionId,
        Instant processedAt,
        String reason
) {
}
