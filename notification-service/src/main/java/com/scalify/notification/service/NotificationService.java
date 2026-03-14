package com.scalify.notification.service;

import com.scalify.common.events.PaymentProcessedEvent;
import com.scalify.common.events.PaymentStatus;
import com.scalify.notification.domain.NotificationLog;
import com.scalify.notification.repository.NotificationLogRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationLogRepository notificationLogRepository;
    private final JavaMailSender javaMailSender;

    public NotificationService(NotificationLogRepository notificationLogRepository, JavaMailSender javaMailSender) {
        this.notificationLogRepository = notificationLogRepository;
        this.javaMailSender = javaMailSender;
    }

    @Transactional
    @KafkaListener(topics = "${scalify.events.payment-processed-topic}", groupId = "notification-service")
    public void handlePaymentProcessed(PaymentProcessedEvent event) {
        String subject = event.status() == PaymentStatus.SUCCESS
                ? "Order confirmed"
                : "Payment failed";
        String message = event.status() == PaymentStatus.SUCCESS
                ? "Your order " + event.orderId() + " has been confirmed with transaction " + event.transactionId()
                : "Your payment for order " + event.orderId() + " failed. Reason: " + event.reason();

        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setTo("user-" + event.userId() + "@scalify.local");
        mailMessage.setSubject(subject);
        mailMessage.setText(message);
        javaMailSender.send(mailMessage);

        notificationLogRepository.save(new NotificationLog(
                event.orderId(),
                event.userId(),
                "EMAIL",
                subject,
                message,
                "SENT",
                Instant.now()
        ));
    }

    @Transactional(readOnly = true)
    public List<NotificationLog> getNotificationsForUser(Long userId) {
        return notificationLogRepository.findByUserIdOrderBySentAtDesc(userId);
    }
}
