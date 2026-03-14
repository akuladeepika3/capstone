package com.scalify.payment.service;

import com.scalify.common.events.PaymentStatus;
import com.scalify.payment.domain.PaymentRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentServiceTest {

    @Test
    void shouldRetainPaymentDetails() {
        PaymentRecord paymentRecord = new PaymentRecord(
                10L,
                21L,
                new BigDecimal("850.00"),
                "INR",
                PaymentStatus.SUCCESS,
                "txn-123",
                Instant.now(),
                "Payment authorized"
        );

        paymentRecord.setId(55L);

        assertEquals(55L, paymentRecord.getId());
        assertEquals(PaymentStatus.SUCCESS, paymentRecord.getStatus());
        assertEquals("txn-123", paymentRecord.getTransactionId());
    }
}
