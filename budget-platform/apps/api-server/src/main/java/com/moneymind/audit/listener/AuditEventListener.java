package com.moneymind.audit.listener;

import com.moneymind.audit.entity.AuditLog;
import com.moneymind.audit.repository.AuditLogRepository;
import com.moneymind.transaction.event.TransactionCreatedEvent;
import com.moneymind.transaction.event.TransactionDeletedEvent;
import com.moneymind.transaction.event.TransactionUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Persists ledger changes (transaction create/update/delete) to the append-only audit log.
 * Runs inside the publishing transaction, so an audit row only commits if the change itself does.
 * Budget/goal notification events are intentionally NOT audited (they fire on every refresh).
 */
@Component
@RequiredArgsConstructor
public class AuditEventListener {

    private final AuditLogRepository repository;

    @EventListener
    public void on(TransactionCreatedEvent e) {
        save(e.eventId().toString(), e.userId(), e.eventType(), "TRANSACTION", e.transactionId(),
                "Created " + e.type() + " of " + e.amount(), e.occurredAt());
    }

    @EventListener
    public void on(TransactionUpdatedEvent e) {
        save(e.eventId().toString(), e.userId(), e.eventType(), "TRANSACTION", e.transactionId(),
                "Updated transaction to " + e.type() + " of " + e.amount(), e.occurredAt());
    }

    @EventListener
    public void on(TransactionDeletedEvent e) {
        save(e.eventId().toString(), e.userId(), e.eventType(), "TRANSACTION", e.transactionId(),
                "Deleted " + e.type() + " of " + e.amount(), e.occurredAt());
    }

    private void save(String eventId, Long userId, String eventType, String entityType, Long entityId,
                      String summary, java.time.Instant occurredAt) {
        if (repository.existsByEventId(eventId)) {
            return; // idempotent guard
        }
        repository.save(AuditLog.builder()
                .eventId(eventId)
                .userId(userId)
                .eventType(eventType)
                .entityType(entityType)
                .entityId(entityId)
                .summary(summary)
                .createdAt(LocalDateTime.ofInstant(occurredAt, ZoneId.systemDefault()))
                .build());
    }
}
