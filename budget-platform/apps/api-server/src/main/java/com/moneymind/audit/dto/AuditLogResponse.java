package com.moneymind.audit.dto;

import com.moneymind.audit.entity.AuditLog;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long id,
        String eventType,
        String entityType,
        Long entityId,
        String summary,
        LocalDateTime createdAt
) {
    public static AuditLogResponse from(AuditLog a) {
        return new AuditLogResponse(
                a.getId(), a.getEventType(), a.getEntityType(), a.getEntityId(), a.getSummary(), a.getCreatedAt());
    }
}
