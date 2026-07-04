package com.moneymind.transaction.event;

import com.moneymind.shared.events.DomainEvent;
import com.moneymind.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionDeletedEvent(
        UUID eventId,
        Instant occurredAt,
        Long userId,
        Long transactionId,
        TransactionType type,
        BigDecimal amount,
        Long walletId
) implements DomainEvent {

    public static TransactionDeletedEvent of(Long userId, Long transactionId,
            TransactionType type, BigDecimal amount, Long walletId) {
        return new TransactionDeletedEvent(
                UUID.randomUUID(), Instant.now(), userId, transactionId, type, amount, walletId);
    }

    @Override
    public String eventType() { return "TRANSACTION_DELETED"; }
}
