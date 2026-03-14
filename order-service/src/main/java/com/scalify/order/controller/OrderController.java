package com.scalify.order.controller;

import com.scalify.order.domain.CustomerOrder;
import com.scalify.order.domain.OrderLineItem;
import com.scalify.order.service.OrderService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(
            @RequestHeader(name = "X-User-Id", required = false) Long userId,
            @Valid @RequestBody OrderService.CreateOrderRequest request
    ) {
        if (userId == null) {
            throw new IllegalArgumentException("Authenticated user context is required");
        }
        return OrderResponse.from(orderService.createOrder(userId, request));
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable("orderId") Long orderId) {
        return OrderResponse.from(orderService.getOrder(orderId));
    }

    @ExceptionHandler({IllegalArgumentException.class, EntityNotFoundException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequest(RuntimeException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    public record OrderResponse(
            Long id,
            Long userId,
            String status,
            BigDecimal totalAmount,
            String currency,
            String shippingAddress,
            List<OrderLineItemResponse> items
    ) {
        static OrderResponse from(CustomerOrder order) {
            return new OrderResponse(
                    order.getId(),
                    order.getUserId(),
                    order.getStatus().name(),
                    order.getTotalAmount(),
                    order.getCurrency(),
                    order.getShippingAddress(),
                    order.getLineItems().stream().map(OrderLineItemResponse::from).toList()
            );
        }
    }

    public record OrderLineItemResponse(Long productId, String productName, Integer quantity, BigDecimal unitPrice) {
        static OrderLineItemResponse from(OrderLineItem item) {
            return new OrderLineItemResponse(item.getProductId(), item.getProductName(), item.getQuantity(), item.getUnitPrice());
        }
    }

    public record ErrorResponse(String message) {
    }
}
