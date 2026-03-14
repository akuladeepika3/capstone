package com.scalify.order.service;

import com.scalify.common.events.OrderStatus;
import com.scalify.order.domain.CustomerOrder;
import com.scalify.order.domain.OrderLineItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderServiceTest {

    @Test
    void shouldAttachLineItemsAndUpdateOrderStatus() {
        CustomerOrder order = new CustomerOrder(42L, "INR", "Bengaluru, India", new BigDecimal("3750.00"), OrderStatus.PAYMENT_PROCESSING, Instant.now());

        order.addLineItem(new OrderLineItem(1L, "Keyboard", 2, new BigDecimal("1500.00")));
        order.addLineItem(new OrderLineItem(2L, "Mouse", 1, new BigDecimal("750.00")));
        order.markStatus(OrderStatus.CONFIRMED);

        assertEquals(2, order.getLineItems().size());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(new BigDecimal("3750.00"), order.getTotalAmount());
    }
}
