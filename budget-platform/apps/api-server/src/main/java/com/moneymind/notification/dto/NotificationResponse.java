package com.moneymind.notification.dto;

import com.moneymind.notification.entity.Notification;
import com.moneymind.notification.entity.NotificationType;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        boolean read,
        LocalDateTime createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getMessage(),
                n.isReadFlag(),
                n.getCreatedAt()
        );
    }
}
