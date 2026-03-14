package com.scalify.payment.service;

import com.scalify.common.events.OrderCreatedEvent;
import com.scalify.common.events.PaymentProcessedEvent;
import com.scalify.common.events.PaymentStatus;
import com.scalify.payment.domain.PaymentRecord;
import com.scalify.payment.repository.PaymentRecordRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRecordRepository paymentRecordRepository;
    private final KafkaTemplate<String, PaymentProcessedEvent> kafkaTemplate;
    private final String paymentProcessedTopic;

    public PaymentService(
            PaymentRecordRepository paymentRecordRepository,
            KafkaTemplate<String, PaymentProcessedEvent> kafkaTemplate,
            @Value("${scalify.events.payment-processed-topic}") String paymentProcessedTopic
    ) {
        this.paymentRecordRepository = paymentRecordRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.paymentProcessedTopic = paymentProcessedTopic;
    }

    @Cacheable(value = "payments", key = "#orderId")
    @Transactional(readOnly = true)
    public PaymentRecord getByOrderId(Long orderId) {
        return paymentRecordRepository.findByOrderId(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Payment not found for order " + orderId));
    }

    @Transactional
    @CacheEvict(value = "payments", allEntries = true)
    @KafkaListener(topics = "${scalify.events.order-created-topic}", groupId = "payment-service")
    public void processOrderCreated(OrderCreatedEvent event) {
        if (paymentRecordRepository.findByOrderId(event.orderId()).isPresent()) {
            return;
        }

        PaymentStatus status = event.amount().signum() > 0 ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
        String reason = status == PaymentStatus.SUCCESS ? "Payment authorized" : "Invalid payment amount";
        PaymentRecord paymentRecord = paymentRecordRepository.save(new PaymentRecord(
                event.orderId(),
                event.userId(),
                event.amount(),
                event.currency(),
                status,
                "txn-" + UUID.randomUUID(),
                Instant.now(),
                reason
        ));

        kafkaTemplate.send(paymentProcessedTopic, event.orderId().toString(), new PaymentProcessedEvent(
                event.orderId(),
                paymentRecord.getId(),
                event.userId(),
                paymentRecord.getStatus(),
                paymentRecord.getTransactionId(),
                paymentRecord.getProcessedAt(),
                paymentRecord.getReason()
        ));
    }
}
