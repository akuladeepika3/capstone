package com.scalify.payment.controller;

import com.scalify.payment.domain.PaymentRecord;
import com.scalify.payment.service.PaymentService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/order/{orderId}")
    public PaymentResponse getPaymentByOrderId(@PathVariable("orderId") Long orderId) {
        return PaymentResponse.from(paymentService.getByOrderId(orderId));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResponse handleNotFound(EntityNotFoundException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    public record PaymentResponse(
            Long id,
            Long orderId,
            Long userId,
            BigDecimal amount,
            String currency,
            String status,
            String transactionId,
            Instant processedAt,
            String reason
    ) {
        static PaymentResponse from(PaymentRecord paymentRecord) {
            return new PaymentResponse(
                    paymentRecord.getId(),
                    paymentRecord.getOrderId(),
                    paymentRecord.getUserId(),
                    paymentRecord.getAmount(),
                    paymentRecord.getCurrency(),
                    paymentRecord.getStatus().name(),
                    paymentRecord.getTransactionId(),
                    paymentRecord.getProcessedAt(),
                    paymentRecord.getReason()
            );
        }
    }

    public record ErrorResponse(String message) {
    }
}
