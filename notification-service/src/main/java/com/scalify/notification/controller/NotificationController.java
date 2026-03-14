package com.scalify.notification.controller;

import com.scalify.notification.domain.NotificationLog;
import com.scalify.notification.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/me")
    public List<NotificationResponse> getCurrentUserNotifications(
            @RequestHeader(name = "X-User-Id", required = false) Long userId
    ) {
        if (userId == null) {
            throw new IllegalArgumentException("Authenticated user context is required");
        }
        return notificationService.getNotificationsForUser(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleBadRequest(IllegalArgumentException exception) {
        return new ErrorResponse(exception.getMessage());
    }

    public record NotificationResponse(
            Long id,
            Long orderId,
            String channel,
            String subject,
            String message,
            String deliveryStatus,
            Instant sentAt
    ) {
        static NotificationResponse from(NotificationLog notificationLog) {
            return new NotificationResponse(
                    notificationLog.getId(),
                    notificationLog.getOrderId(),
                    notificationLog.getChannel(),
                    notificationLog.getSubject(),
                    notificationLog.getMessage(),
                    notificationLog.getDeliveryStatus(),
                    notificationLog.getSentAt()
            );
        }
    }

    public record ErrorResponse(String message) {
    }
}
