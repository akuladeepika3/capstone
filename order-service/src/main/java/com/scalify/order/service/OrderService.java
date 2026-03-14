package com.scalify.order.service;

import com.scalify.common.events.OrderCreatedEvent;
import com.scalify.common.events.OrderStatus;
import com.scalify.common.events.PaymentProcessedEvent;
import com.scalify.common.events.PaymentStatus;
import com.scalify.order.domain.CustomerOrder;
import com.scalify.order.domain.OrderLineItem;
import com.scalify.order.repository.CustomerOrderRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class OrderService {

    private final CustomerOrderRepository customerOrderRepository;
    private final KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;
    private final String orderCreatedTopic;

    public OrderService(
            CustomerOrderRepository customerOrderRepository,
            KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate,
            @Value("${scalify.events.order-created-topic}") String orderCreatedTopic
    ) {
        this.customerOrderRepository = customerOrderRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.orderCreatedTopic = orderCreatedTopic;
    }

    @Transactional
    @CacheEvict(value = "orders", allEntries = true)
    public CustomerOrder createOrder(Long userId, CreateOrderRequest request) {
        BigDecimal totalAmount = request.items().stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CustomerOrder order = new CustomerOrder(
                userId,
                request.currency().trim().toUpperCase(),
                request.shippingAddress().trim(),
                totalAmount,
                OrderStatus.PAYMENT_PROCESSING,
                Instant.now()
        );

        request.items().forEach(item -> order.addLineItem(new OrderLineItem(
                item.productId(),
                item.productName(),
                item.quantity(),
                item.unitPrice()
        )));

        CustomerOrder savedOrder = customerOrderRepository.save(order);
        kafkaTemplate.send(orderCreatedTopic, savedOrder.getId().toString(), new OrderCreatedEvent(
                savedOrder.getId(),
                savedOrder.getUserId(),
                savedOrder.getTotalAmount(),
                savedOrder.getCurrency(),
                savedOrder.getCreatedAt()
        ));
        return savedOrder;
    }

    @Cacheable(value = "orders", key = "#orderId")
    @Transactional(readOnly = true)
    public CustomerOrder getOrder(Long orderId) {
        return customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new EntityNotFoundException("Order not found: " + orderId));
    }

    @Transactional
    @CacheEvict(value = "orders", allEntries = true)
    @KafkaListener(topics = "${scalify.events.payment-processed-topic}", groupId = "order-service")
    public void handlePaymentProcessed(PaymentProcessedEvent event) {
        CustomerOrder order = getOrder(event.orderId());
        if (event.status() == PaymentStatus.SUCCESS) {
            order.markStatus(OrderStatus.CONFIRMED);
        } else {
            order.markStatus(OrderStatus.PAYMENT_FAILED);
        }
        customerOrderRepository.save(order);
    }

    public record CreateOrderRequest(
            @NotBlank String currency,
            @NotBlank String shippingAddress,
            @Valid @NotEmpty List<CreateOrderItemRequest> items
    ) {
    }

    public record CreateOrderItemRequest(
            @NotNull Long productId,
            @NotBlank String productName,
            @NotNull @Min(1) Integer quantity,
            @NotNull BigDecimal unitPrice
    ) {
    }
}
