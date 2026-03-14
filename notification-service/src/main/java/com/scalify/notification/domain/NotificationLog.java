package com.scalify.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "notifications")
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String channel;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, length = 2000)
    private String message;

    @Column(nullable = false)
    private String deliveryStatus;

    @Column(nullable = false)
    private Instant sentAt;

    protected NotificationLog() {
    }

    public NotificationLog(
            Long orderId,
            Long userId,
            String channel,
            String subject,
            String message,
            String deliveryStatus,
            Instant sentAt
    ) {
        this.orderId = orderId;
        this.userId = userId;
        this.channel = channel;
        this.subject = subject;
        this.message = message;
        this.deliveryStatus = deliveryStatus;
        this.sentAt = sentAt;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getChannel() {
        return channel;
    }

    public String getSubject() {
        return subject;
    }

    public String getMessage() {
        return message;
    }

    public String getDeliveryStatus() {
        return deliveryStatus;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
