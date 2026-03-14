package com.scalify.notification.service;

import com.scalify.notification.domain.NotificationLog;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NotificationServiceTest {

    @Test
    void shouldExposeNotificationDetails() {
        NotificationLog notificationLog = new NotificationLog(
                100L,
                7L,
                "EMAIL",
                "Order confirmed",
                "Your order has been confirmed",
                "SENT",
                Instant.now()
        );

        assertEquals(100L, notificationLog.getOrderId());
        assertEquals(7L, notificationLog.getUserId());
        assertEquals("EMAIL", notificationLog.getChannel());
        assertEquals("SENT", notificationLog.getDeliveryStatus());
    }
}
